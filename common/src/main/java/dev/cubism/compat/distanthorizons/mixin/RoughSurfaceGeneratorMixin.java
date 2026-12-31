package dev.cubism.compat.distanthorizons.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seibel.distanthorizons.api.enums.worldGeneration.EDhApiWorldGenerationStep;
import com.seibel.distanthorizons.api.objects.data.DhApiTerrainDataPoint;
import com.seibel.distanthorizons.api.objects.data.IDhApiFullDataSource;
import com.seibel.distanthorizons.common.wrappers.block.BlockStateWrapper_neoforge;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.DhRoughSurfaceGenerator_neoforge;
import com.seibel.distanthorizons.core.wrapperInterfaces.block.IBlockStateWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IBiomeWrapper;
import com.seibel.distanthorizons.core.wrapperInterfaces.world.IServerLevelWrapper;
import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Distant Horizons first draws a quick surface from the terrain noise, then replaces it with LODs from generated chunks.
 * The noise has terrain everywhere, but a cube world has blocks only in the six face regions: the chunk generation clears
 * the rest. Without this the quick pass draws vanilla terrain around the faces until the chunk pass removes it.
 */
@Mixin(value = DhRoughSurfaceGenerator_neoforge.class, remap = false)
abstract class RoughSurfaceGeneratorMixin {
	@Shadow
	@Final
	private IServerLevelWrapper serverLevelWrapper;

	/** The bottom of the wedge under the column being written, counted from the bottom of the level. */
	@Unique
	private static final ThreadLocal<int[]> WEDGE_FLOOR = ThreadLocal.withInitial(() -> new int[] {Integer.MIN_VALUE});

	@Unique
	private @Nullable SeamLayout cubism$layout() {
		return SeamLayout.of((ServerLevel) this.serverLevelWrapper.getWrappedMcObject());
	}

	@Unique
	private static int fromCenter(SeamLayout layout, int x, int z) {
		return Math.max(Math.abs(x - layout.offsetX(layout.faceIndexAt(x))), Math.abs(z));
	}

	/**
	 * The quick pass fills water flat to sea level, but near an edge the sea curves down with the rounded edge. Each
	 * column takes the sea of the chunk pass, and the draw drops the water past the diagonal. Leaving the water out
	 * near the edges instead left the sides of the sea standing as walls in the LODs that the chunk pass did not reach.
	 */
	@ModifyExpressionValue(method = "generateSurface", at = {
		@At(value = "FIELD", target = "Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/DhRoughSurfaceGenerator$GenParams_neoforge;relativeSeaLevel:I", ordinal = 1),
		@At(value = "FIELD", target = "Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/DhRoughSurfaceGenerator$GenParams_neoforge;relativeSeaLevel:I", ordinal = 2)
	})
	private int cubism$seaOfColumn(int relativeSea, @Local(name = "blockX") int blockX, @Local(name = "blockZ") int blockZ) {
		SeamLayout layout = this.cubism$layout();
		if (layout == null || layout.nether || !layout.inRegion(blockX, blockZ)) {
			return relativeSea;
		}
		int bottom = this.serverLevelWrapper.getMinHeight();
		return layout.seaLevelAt(blockX, blockZ, relativeSea + bottom) - bottom;
	}

	@WrapOperation(method = "generateSurface", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/DhRoughSurfaceGenerator_neoforge;populateSurfaceWaterAir(Ljava/util/ArrayList;IIZLcom/seibel/distanthorizons/core/wrapperInterfaces/block/IBlockStateWrapper;Lcom/seibel/distanthorizons/core/wrapperInterfaces/world/IBiomeWrapper;I)V"))
	private void cubism$holdWedgeFloor(DhRoughSurfaceGenerator_neoforge generator, ArrayList<?> points, int water, int surface, boolean cold, IBlockStateWrapper block,
			IBiomeWrapper biome, int maxHeight, Operation<Void> original, @Local(name = "blockX") int blockX, @Local(name = "blockZ") int blockZ) {
		SeamLayout layout = this.cubism$layout();
		int[] floor = WEDGE_FLOOR.get();
		if (layout != null && !layout.nether && layout.inRegion(blockX, blockZ)) {
			floor[0] = layout.centerY + fromCenter(layout, blockX, blockZ) - this.serverLevelWrapper.getMinHeight();
		}
		try {
			original.call(generator, points, water, surface, cold, block, biome, maxHeight);
		} finally {
			floor[0] = Integer.MIN_VALUE;
		}
	}

	/**
	 * The quick pass stands each column on the bottom of the level. Near an edge most of that column lies past the
	 * diagonal, in the wedge of the next face, and once folded it stood out over that face's terrain as a slab. The
	 * column now starts at the bottom of its own wedge, where the chunk pass ends it too.
	 */
	@ModifyArg(method = "populateSurfaceWaterAir", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/objects/data/DhApiTerrainDataPoint;create(BIIIILcom/seibel/distanthorizons/api/interfaces/block/IDhApiBlockStateWrapper;Lcom/seibel/distanthorizons/api/interfaces/block/IDhApiBiomeWrapper;)Lcom/seibel/distanthorizons/api/objects/data/DhApiTerrainDataPoint;", ordinal = 0), index = 3)
	private int cubism$standOnWedgeFloor(int bottom, @Local(argsOnly = true, ordinal = 1) int surfaceHeight) {
		int floor = WEDGE_FLOOR.get()[0];
		return floor == Integer.MIN_VALUE ? bottom : Math.max(bottom, Math.min(floor, surfaceHeight - 1));
	}

	/**
	 * A face region reaches past the edge of its face, and the strip holds the terrain of the face down to the diagonal.
	 * The quick pass left it empty, and DH took an empty column as not yet generated: it never drew the strip in the far
	 * LODs, which only the quick pass makes. Where the surface lies past the diagonal the column is air.
	 */
	@WrapOperation(method = "generateSurface", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/api/objects/data/IDhApiFullDataSource;setApiDataPointColumn(IILcom/seibel/distanthorizons/api/enums/worldGeneration/EDhApiWorldGenerationStep;Ljava/util/List;)Ljava/util/List;"))
	private List<DhApiTerrainDataPoint> cubism$onlyOnFaces(IDhApiFullDataSource source, int x, int z, EDhApiWorldGenerationStep step, List<DhApiTerrainDataPoint> points,
			Operation<List<DhApiTerrainDataPoint>> original, @Local(name = "blockX") int blockX, @Local(name = "blockZ") int blockZ,
			@Local(name = "relativeSurfaceHeight") int surfaceHeight, @Local(name = "biomeWrapper") IBiomeWrapper biome) {
		SeamLayout layout = this.cubism$layout();
		if (layout == null) {
			return original.call(source, x, z, step, points);
		}
		if (!layout.inRegion(blockX, blockZ)) {
			return points;
		}
		if (fromCenter(layout, blockX, blockZ) > layout.radius && !layout.insideWedge(blockX, surfaceHeight + this.serverLevelWrapper.getMinHeight() - 1, blockZ)) {
			return original.call(source, x, z, step, new ArrayList<>(List.of(
				DhApiTerrainDataPoint.create((byte) 0, 0, 15, 0, this.serverLevelWrapper.getMaxHeight(), BlockStateWrapper_neoforge.AIR, biome))));
		}
		return original.call(source, x, z, step, points);
	}
}

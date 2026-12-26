package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.spongepowered.asm.mixin.Unique;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.state.BlockState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.worldgen.SeamFluidPicker;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Terrain, height searches and carvers all ask the aquifer of the noise chunk. */
@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
	@Shadow @Final @Mutable private Aquifer aquifer;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$seaOfTheCube(CallbackInfo ci, @Local(argsOnly = true) Aquifer.FluidPicker picker,
			@Local(argsOnly = true) NoiseSettings column) {
		if (picker instanceof SeamFluidPicker sea) {
			this.aquifer = cubism$notUnder(column.minY(), sea.around(this.aquifer));
		}
	}

	/**
	 * A chunk may start above the bottom of the world, see {@code SeamLayout#generationFloor}. The aquifer holds nothing
	 * under that, and a carver that reaches down there must leave the block alone.
	 */
	@Unique
	private static Aquifer cubism$notUnder(int minY, Aquifer aquifer) {
		return new Aquifer() {
			@Override
			public BlockState computeSubstance(DensityFunction.FunctionContext context, double density) {
				return context.blockY() < minY ? null : aquifer.computeSubstance(context, density);
			}

			@Override
			public boolean shouldScheduleFluidUpdate() {
				return aquifer.shouldScheduleFluidUpdate();
			}
		};
	}

	@ModifyReturnValue(method = "forChunk", at = @At("RETURN"))
	private static NoiseChunk cubism$rememberCut(NoiseChunk noise, @Local(argsOnly = true) ChunkAccess chunk,
			@Local(argsOnly = true) NoiseGeneratorSettings generator, @Local(argsOnly = true) Aquifer.FluidPicker picker) {
		if (picker instanceof SeamFluidPicker sea) {
			// The column of the world, as vanilla clamps it: the noise settings of a cube reach far under most worlds.
			NoiseSettings full = generator.noiseSettings().clampToHeightAccessor(chunk);
			((NoiseChunkMixin) (Object) noise).cubism$cut = sea.layout().fromGenerationFloor(full, chunk.getPos()).minY() - full.minY();
		}
		return noise;
	}

	/** How far above the bottom of the noise column this chunk starts. */
	@Unique
	private int cubism$cut;

	/**
	 * The preliminary surface is searched for down the whole column. Surface rules and aquifers need it where it lies
	 * under the floor of the chunk too: without it, the ground at a wedge wall stayed bare stone.
	 */
	@ModifyExpressionValue(
		method = "computePreliminarySurfaceLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseSettings;minY()I")
	)
	private int cubism$searchFromBottom(int minY) {
		return minY - this.cubism$cut;
	}

	@ModifyExpressionValue(
		method = "computePreliminarySurfaceLevel",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseSettings;height()I")
	)
	private int cubism$searchWholeColumn(int height) {
		return height + this.cubism$cut;
	}

	/** The noise under the wedge floor of a chunk was wasted work, as everything there is cleared. */
	@ModifyExpressionValue(
		method = "forChunk",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseSettings;clampToHeightAccessor(Lnet/minecraft/world/level/LevelHeightAccessor;)Lnet/minecraft/world/level/levelgen/NoiseSettings;")
	)
	private static NoiseSettings cubism$fromWedgeFloor(NoiseSettings column, @Local(argsOnly = true) ChunkAccess chunk,
			@Local(argsOnly = true) Aquifer.FluidPicker picker) {
		return picker instanceof SeamFluidPicker sea ? sea.layout().fromGenerationFloor(column, chunk.getPos()) : column;
	}
}

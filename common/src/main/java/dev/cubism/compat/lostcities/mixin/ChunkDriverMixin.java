package dev.cubism.compat.lostcities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import mcjty.lostcities.worldgen.ChunkDriver;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ChunkDriver.class, remap = false)
public abstract class ChunkDriverMixin {
	@Shadow
	private LevelAccessor region;

	/** The height is the top block of the mod. Past the diagonal it was left out, and with it all below, see {@link SectionCacheMixin}. */
	@WrapOperation(method = "actuallyGenerate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/Heightmap;update(IIILnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean cubism$heightInsideWedge(
		Heightmap heightmap, int x, int y, int z, BlockState state, Operation<Boolean> original, @Local(argsOnly = true) ChunkAccess chunk
	) {
		SeamLayout layout = this.region instanceof WorldGenLevel level ? SeamLayout.of(level.getLevel()) : null;
		if (layout != null && !layout.insideWedge(chunk.getPos().getBlockX(x), y, chunk.getPos().getBlockZ(z))) {
			return false;
		}
		return original.call(heightmap, x, y, z, state);
	}
}

package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
	/**
	 * Generation marks water for an update before the space outside the wedge is cleared. Vanilla sets the block of
	 * every mark again, also when it did not change, and a block set outside the wedge goes to the face that owns the
	 * position. The cleared air of one face then cut holes in the sea of the next.
	 */
	@WrapOperation(
		method = "postProcessGeneration",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z")
	)
	private boolean cubism$keepNextFace(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout != null && layout.inRegion(pos.getX(), pos.getZ()) && !layout.insideWedge(pos.getX(), pos.getY(), pos.getZ())) {
			return false;
		}
		return original.call(level, pos, state, flags);
	}
}

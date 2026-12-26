package dev.cubism.mixin.mob;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GroundPathNavigation.class)
public abstract class GroundPathNavigationMixin {
	/**
	 * A target across a seam lies outside the wedge of the mob, where storage is cleared air. The vanilla search for
	 * the surface finds no block in that column and returns the top of the world, so the mob climbs as high as it can.
	 * The target is an entity position, which is already at the surface.
	 */
	/** The chunk holds cleared air past the wedge. The level reads the block of the owner there, as the walk does. */
	@WrapOperation(method = "createPath(Lnet/minecraft/core/BlockPos;I)Lnet/minecraft/world/level/pathfinder/Path;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$targetAcrossSeam(LevelChunk chunk, BlockPos pos, Operation<BlockState> original) {
		SeamLayout layout = SeamLayout.of(chunk.getLevel());
		return layout != null && !layout.insideWedge(pos.getX(), pos.getY(), pos.getZ()) ? chunk.getLevel().getBlockState(pos) : original.call(chunk, pos);
	}
}

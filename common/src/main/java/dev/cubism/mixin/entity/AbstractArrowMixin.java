package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An arrow can stop up to a block past the edge, in a block of the next face. The server does not send that it stopped:
 * the client finds the block itself. It found cleared air there and flew on, with its bubbles, until the server put the
 * arrow back once a second, again and again. In its tick, the arrow of the client now reads the blocks that the arrow
 * of the server reads.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;")
	)
	private BlockState cubism$blockAcrossSeam(Level level, BlockPos pos, Operation<BlockState> original) {
		return level.isClientSide() ? SeamInteraction.predict(() -> original.call(level, pos)) : original.call(level, pos);
	}

	@WrapOperation(
		method = "tick",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;")
	)
	private BlockHitResult cubism$hitAcrossSeam(Level level, ClipContext context, Operation<BlockHitResult> original) {
		return level.isClientSide() ? SeamInteraction.predict(() -> original.call(level, context)) : original.call(level, context);
	}
}

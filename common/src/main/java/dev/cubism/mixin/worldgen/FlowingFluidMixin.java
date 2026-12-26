package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The space outside a wedge belongs to other faces, so fluids must not flow into it. Upstream lets them flow on to the
 * neighbor face instead, which comes with the crossing of blocks over seams.
 */
@Mixin(FlowingFluid.class)
public abstract class FlowingFluidMixin {
	@Inject(method = "canSpreadTo", at = @At("HEAD"), cancellable = true)
	private void cubism$notOutsideTheWedge(
		BlockGetter level, BlockPos fromPos, BlockState fromState, Direction direction, BlockPos toPos, BlockState toState,
		FluidState toFluid, Fluid fluid, CallbackInfoReturnable<Boolean> cir
	) {
		if (level instanceof ServerLevel serverLevel) {
			SeamLayout layout = SeamLayout.of(serverLevel);
			if (layout != null && !layout.insideWedge(toPos.getX(), toPos.getY(), toPos.getZ())) {
				cir.setReturnValue(false);
			}
		}
	}
}

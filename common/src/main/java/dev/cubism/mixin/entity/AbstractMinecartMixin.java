package dev.cubism.mixin.entity;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.seam.SeamCrossing;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A cart on its way across an edge moves along the gap there in place of the minecart physics (SeamCrossing.guideAcross). */
@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
	/** A guided cart goes straight to the rail across, in place of the rail physics. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;moveAlongTrack(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
	private void cubism$guideOnRail(AbstractMinecart cart, BlockPos pos, BlockState state, Operation<Void> original) {
		if (SeamCrossing.guideAcross(cart) < 0.0) {
			original.call(cart, pos, state);
		}
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;comeOffTrack()V"))
	private void cubism$guideOffRail(AbstractMinecart cart, Operation<Void> original) {
		if (SeamCrossing.guideAcross(cart) < 0.0) {
			original.call(cart);
		}
	}
}

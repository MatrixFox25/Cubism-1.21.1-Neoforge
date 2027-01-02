package dev.cubism.neoforge.client.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRidingHandler;
import dev.cubism.neoforge.compat.verticalchainconveyors.EdgeWheels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player who rides a chain comes to the next wheel at an angle of the face of that. */
@Mixin(value = ChainConveyorRidingHandler.class, priority = 1100, remap = false)
public abstract class ChainConveyorRidingHandlerMixin {
	@WrapOperation(method = "@cubism:handler(vccRiderTargetLoopEntry)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;targetEntryAngle(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Z)F"))
	private static float cubism$arriveOverEdge(BlockPos back, Direction facing, Direction targetFacing, boolean reversed, Operation<Float> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		EdgeWheels wheels = EdgeWheels.of(conveyor.getLevel(), conveyor.getBlockPos(), back.multiply(-1), facing, targetFacing);
		return wheels == null ? original.call(back, facing, targetFacing, reversed) : wheels.entryAngle(reversed);
	}
}

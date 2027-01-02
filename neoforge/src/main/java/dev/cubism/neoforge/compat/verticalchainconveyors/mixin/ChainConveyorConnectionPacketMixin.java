package dev.cubism.neoforge.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import dev.cubism.neoforge.compat.verticalchainconveyors.EdgeWheels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whether a chain is too steep for two wheels shows only in one frame. */
@Mixin(value = ChainConveyorConnectionPacket.class, priority = 1100, remap = false)
public abstract class ChainConveyorConnectionPacketMixin {
	@WrapOperation(method = "@cubism:handler(vccEnforceConnectionPolicy)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;connectionValidation(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionValidation;"))
	private VCCChainConveyorMath.ConnectionValidation cubism$steepOverEdge(BlockPos connection, Direction facing, Direction targetFacing, Operation<VCCChainConveyorMath.ConnectionValidation> original,
		@Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		EdgeWheels wheels = EdgeWheels.of(conveyor.getLevel(), conveyor.getBlockPos(), connection, facing, targetFacing);
		return wheels == null ? original.call(connection, facing, targetFacing) : wheels.validation();
	}
}

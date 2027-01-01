package dev.cubism.neoforge.client.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorVisual;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The same guards, when Flywheel draws them. */
@Mixin(value = ChainConveyorVisual.class, priority = 1100, remap = false)
public abstract class ChainConveyorVisualMixin {
	@WrapOperation(method = "@cubism:handler(vccFixGuardOrientations)", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;atan2(DD)D"))
	private double cubism$guardOverEdge(double y, double x, Operation<Double> original, @Local ChainConveyorBlockEntity conveyor, @Local(ordinal = 1) BlockPos connection) {
		if (!EdgeChain.over(conveyor.getLevel(), conveyor.getBlockPos(), connection)) {
			return original.call(y, x);
		}
		Direction facing = conveyor.getBlockState().getValue(BlockStateProperties.FACING);
		return Math.toRadians(VCCChainConveyorMath.connectionDirectionAngle(EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection), facing.getAxis()));
	}
}

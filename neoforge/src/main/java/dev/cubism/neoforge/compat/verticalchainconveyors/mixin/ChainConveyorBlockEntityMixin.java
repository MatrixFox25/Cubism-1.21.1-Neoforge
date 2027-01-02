package dev.cubism.neoforge.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.cubism.neoforge.compat.verticalchainconveyors.EdgeWheels;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The chains of a wheel that stands upright or hangs, to a wheel of the next face. */
@Mixin(value = ChainConveyorBlockEntity.class, priority = 1100, remap = false)
public abstract class ChainConveyorBlockEntityMixin {
	@Unique
	private @Nullable EdgeWheels cubism$wheels(BlockPos connection, Direction facing, Direction targetFacing) {
		BlockEntity self = (BlockEntity) (Object) this;
		return EdgeWheels.of(self.getLevel(), self.getBlockPos(), connection, facing, targetFacing);
	}

	@WrapOperation(method = "@cubism:handler(vccPropagateRotationToChainConveyor)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;rotationSpeedModifier(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)F"))
	private float cubism$speedOverEdge(BlockPos diff, Direction facing, Direction targetFacing, Operation<Float> original, @Local(argsOnly = true) KineticBlockEntity target) {
		EdgeWheels wheels = this.cubism$wheels(target.getBlockPos().subtract(((BlockEntity) (Object) this).getBlockPos()), facing, targetFacing);
		return wheels == null ? original.call(diff, facing, targetFacing) : wheels.speedModifier();
	}

	@WrapOperation(method = {"@cubism:handler(vccCalculateConnectionStats)", "@cubism:handler(vccAddLoopingPackageAtTargetEntry)", "@cubism:handler(vccForPointsAlongChains)"}, at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;effectiveConnectionReversed(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;ZZ)Z"))
	private boolean cubism$runOverEdge(BlockPos connection, Direction facing, Direction targetFacing, boolean reversed, boolean powered, Operation<Boolean> original) {
		EdgeWheels wheels = this.cubism$wheels(connection, facing, targetFacing);
		return wheels == null ? original.call(connection, facing, targetFacing, reversed, powered) : wheels.runReversed(reversed, powered);
	}

	@WrapOperation(method = "@cubism:handler(vccCalculateConnectionStats)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;calculateConnectionStats(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Z)Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionStats;"))
	private VCCChainConveyorMath.ConnectionStats cubism$chainOverEdge(BlockPos pos, BlockPos connection, Direction facing, Direction targetFacing, boolean reversed, Operation<VCCChainConveyorMath.ConnectionStats> original) {
		EdgeWheels wheels = this.cubism$wheels(connection, facing, targetFacing);
		return wheels == null ? original.call(pos, connection, facing, targetFacing, reversed) : wheels.stats(reversed);
	}

	/** Two wheels with the same way in storage lie different ways on two faces. */
	@WrapOperation(method = "@cubism:handler(vccAddLoopingPackageAtTargetEntry)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;sameFacing(Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)Z"))
	private boolean cubism$notTheSameWay(Direction facing, Direction targetFacing, Operation<Boolean> original, @Local(argsOnly = true) ChainConveyorBlockEntity target) {
		return this.cubism$wheels(target.getBlockPos().subtract(((BlockEntity) (Object) this).getBlockPos()), facing, targetFacing) == null && original.call(facing, targetFacing);
	}

	@WrapOperation(method = "@cubism:handler(vccAddLoopingPackageAtTargetEntry)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;targetEntryAngle(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Z)F"))
	private float cubism$arriveOverEdge(BlockPos back, Direction facing, Direction targetFacing, boolean reversed, Operation<Float> original) {
		EdgeWheels wheels = this.cubism$wheels(back.multiply(-1), facing, targetFacing);
		return wheels == null ? original.call(back, facing, targetFacing, reversed) : wheels.entryAngle(reversed);
	}

	@WrapOperation(method = "@cubism:handler(vccForPointsAlongChains)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;forPointsAlongChains(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;ZLcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionStats;ILjava/util/function/Consumer;)V"))
	private void cubism$pointsOverEdge(BlockPos pos, Direction facing, Direction targetFacing, BlockPos connection, boolean reversed, VCCChainConveyorMath.ConnectionStats stats, int positions,
		Consumer<Vec3> callback, Operation<Void> original) {
		EdgeWheels wheels = this.cubism$wheels(connection, facing, targetFacing);
		if (wheels == null) {
			original.call(pos, facing, targetFacing, connection, reversed, stats, positions, callback);
		} else {
			wheels.forPoints(reversed, stats, positions, callback);
		}
	}
}

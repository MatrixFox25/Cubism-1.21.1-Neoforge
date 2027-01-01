package dev.cubism.neoforge.client.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeChain;
import dev.cubism.neoforge.compat.verticalchainconveyors.EdgeWheels;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** As the mixin for Create, for the form that the mod gives the check and the preview of a chain. */
@Mixin(value = ChainConveyorConnectionHandler.class, priority = 1100, remap = false)
public abstract class ChainConveyorConnectionHandlerMixin {
	@Shadow
	private static BlockPos firstPos;

	@WrapOperation(method = "@cubism:handler(vccValidateAndConnect)", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private static boolean cubism$closeOverEdge(BlockPos pos, Vec3i first, double distance, Operation<Boolean> original) {
		return original.call(pos, AcrossEdges.shown(Minecraft.getInstance().level, new BlockPos(first), pos), distance);
	}

	@WrapOperation(method = "@cubism:handler(vccValidateAndConnect)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;connectionValidation(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;)Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionValidation;"))
	private static VCCChainConveyorMath.ConnectionValidation cubism$steepOverEdge(BlockPos connection, Direction facing, Direction targetFacing, Operation<VCCChainConveyorMath.ConnectionValidation> original) {
		EdgeWheels wheels = EdgeWheels.of(Minecraft.getInstance().level, firstPos, connection, facing, targetFacing);
		return wheels == null ? original.call(connection, facing, targetFacing) : wheels.validation();
	}

	@WrapOperation(method = "@cubism:handler(vccValidateAndConnect)", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$costOverEdge(BlockPos connection, Operation<Integer> original) {
		return original.call(EdgeChain.way(Minecraft.getInstance().level, firstPos, connection));
	}

	@WrapOperation(method = "@cubism:handler(vccDrawConnectionPreview)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;calculateConnectionStats(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Z)Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionStats;"))
	private static VCCChainConveyorMath.ConnectionStats cubism$chainOverEdge(BlockPos pos, BlockPos connection, Direction facing, Direction targetFacing, boolean reversed, Operation<VCCChainConveyorMath.ConnectionStats> original) {
		EdgeWheels wheels = EdgeWheels.of(Minecraft.getInstance().level, pos, connection, facing, targetFacing);
		return wheels == null ? original.call(pos, connection, facing, targetFacing, reversed) : wheels.stats(reversed);
	}

	@WrapOperation(method = "@cubism:handler(vccDrawConnectionPreview)", at = @At(value = "INVOKE", target = "Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath;chainRuns(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;ZLcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ConnectionStats;)Lcom/osyris/verticalchainconveyors/VCCChainConveyorMath$ChainRuns;"))
	private static VCCChainConveyorMath.ChainRuns cubism$runsOverEdge(BlockPos pos, Direction facing, Direction targetFacing, BlockPos connection, boolean reversed, VCCChainConveyorMath.ConnectionStats stats,
		Operation<VCCChainConveyorMath.ChainRuns> original) {
		EdgeWheels wheels = EdgeWheels.of(Minecraft.getInstance().level, pos, connection, facing, targetFacing);
		return wheels == null ? original.call(pos, facing, targetFacing, connection, reversed, stats) : wheels.runs(reversed, stats);
	}
}

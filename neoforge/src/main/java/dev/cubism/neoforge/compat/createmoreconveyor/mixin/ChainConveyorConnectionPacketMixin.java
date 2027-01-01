package dev.cubism.neoforge.compat.createmoreconveyor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** More Conveyor has its own form of this packet, for chains of other items. A chain over an edge is as long as it is on the cube there too. */
@Mixin(value = ChainConveyorConnectionPacket.class, priority = 1100, remap = false)
public abstract class ChainConveyorConnectionPacketMixin {
	@WrapOperation(method = "@cubism:handler(cmc$applyConnectorSettings)", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distToCenterSqr(DDD)D"))
	private double cubism$lengthOverEdge(BlockPos pos, double x, double y, double z, Operation<Double> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		return pos.distSqr(AcrossEdges.shown(conveyor.getLevel(), BlockPos.containing(x, y, z), pos));
	}

	@WrapOperation(method = "@cubism:handler(cmc$applyConnectorSettings)", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private int cubism$costOverEdge(BlockPos connection, Operation<Integer> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		return original.call(EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection));
	}
}

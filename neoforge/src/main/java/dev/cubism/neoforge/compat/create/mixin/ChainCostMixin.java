package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlock;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A chain over an edge costs, and gives back, what its length on the cube does. */
@Mixin({ChainConveyorBlock.class, ChainConveyorConnectionPacket.class})
public abstract class ChainCostMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$costOverEdge(BlockPos connection, Operation<Integer> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		return original.call(EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection));
	}
}

package dev.cubism.neoforge.compat.createmoreconveyor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What is left of a broken chain is what it cost. */
@Mixin(value = ChainConveyorBlockEntity.class, priority = 1100, remap = false)
public abstract class ChainConveyorBlockEntityMixin {
	@WrapOperation(method = "@cubism:handler(cmc$overrideChainDestroyed)", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private int cubism$costOverEdge(BlockPos connection, Operation<Integer> original) {
		BlockEntity self = (BlockEntity) (Object) this;
		return original.call(EdgeChain.way(self.getLevel(), self.getBlockPos(), connection));
	}
}

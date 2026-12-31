package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A belt that ends at an edge hands its items on to the belt, depot or basin that goes on around the corner. */
@Mixin(BeltInventory.class)
public abstract class BeltEndMixin {
	@Shadow
	@Final
	BeltBlockEntity belt;

	@WrapOperation(method = {"tick", "resolveEnding"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
	private BlockEntityBehaviour cubism$aroundEdge(BlockGetter level, BlockPos next, BehaviourType<?> type, Operation<BlockEntityBehaviour> original) {
		return type == DirectBeltInputBehaviour.TYPE ? AcrossEdges.inputAhead((Level) level, next, this.belt.getMovementFacing()) : original.call(level, next, type);
	}
}

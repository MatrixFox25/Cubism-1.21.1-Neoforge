package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A drain and a saw move items on as a belt does, see BeltEndMixin. */
@Mixin({ItemDrainBlockEntity.class, SawBlockEntity.class})
public abstract class MachineEndMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
	private BlockEntityBehaviour cubism$aroundEdge(BlockGetter level, BlockPos next, BehaviourType<?> type, Operation<BlockEntityBehaviour> original) {
		BlockPos way = next.subtract(((BlockEntity) (Object) this).getBlockPos());
		return type == DirectBeltInputBehaviour.TYPE ? AcrossEdges.inputAhead((Level) level, next, Direction.getNearest(way.getX(), way.getY(), way.getZ()))
			: original.call(level, next, type);
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.BeltInventory;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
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
		return type == DirectBeltInputBehaviour.TYPE ? AcrossEdges.inputAhead((Level) level, next, EdgeBelt.end(this.belt).getMovementFacing()) : original.call(level, next, type);
	}

	/** The way out at the end is that of the last segment, on the face where that lies. */
	@WrapOperation(method = {"tick", "resolveEnding"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;getMovementFacing()Lnet/minecraft/core/Direction;"))
	private Direction cubism$wayOfEnd(BeltBlockEntity belt, Operation<Direction> original) {
		return original.call(EdgeBelt.end(belt));
	}

	@WrapOperation(method = "canInsertAtFromSide", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;getMovementFacing()Lnet/minecraft/core/Direction;"))
	private Direction cubism$wayOfSegment(BeltBlockEntity belt, Operation<Direction> original, int segment, Direction side) {
		return original.call(EdgeBelt.segment(belt, segment));
	}

	@WrapOperation(method = "eject", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;getBeltChainDirection()Lnet/minecraft/core/Vec3i;"))
	private Vec3i cubism$throwFromSegment(BeltBlockEntity belt, Operation<Vec3i> original, TransportedItemStack stack) {
		return original.call(EdgeBelt.segment(belt, Mth.floor(stack.beltPosition)));
	}
}

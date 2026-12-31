package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.TurnedPipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pump finds the pipes of the next face, and the tanks and pumps at their ends, see TurnedPipe. */
@Mixin(PumpBlockEntity.class)
public abstract class PumpBlockEntityMixin {
	/** Create stops at another pump by its class, which a turned view does not have. */
	@WrapOperation(method = "distributePressureTo", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/FluidPropagator;getPipe(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Lcom/simibubi/create/content/fluids/FluidTransportBehaviour;"))
	private FluidTransportBehaviour cubism$stopAtPump(BlockGetter level, BlockPos pos, Operation<FluidTransportBehaviour> original) {
		FluidTransportBehaviour pipe = original.call(level, pos);
		return pipe instanceof TurnedPipe && pipe.blockEntity instanceof PumpBlockEntity ? null : pipe;
	}

	@WrapOperation(method = "hasReachedValidEndpoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private BlockEntity cubism$endAcrossEdge(LevelAccessor level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	@WrapOperation(method = "hasReachedValidEndpoint", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/fluids/pump/PumpBlockEntity;isFront(Lnet/minecraft/core/Direction;)Z"))
	private boolean cubism$sideOfPump(PumpBlockEntity pump, Direction side, Operation<Boolean> original) {
		return original.call(pump, AcrossEdges.turn(pump.getLevel(), ((BlockEntity) (Object) this).getBlockPos(), pump.getBlockPos(), side));
	}

	@WrapOperation(method = "hasReachedValidEndpoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getCapability(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object cubism$sideOfTank(Level level, BlockCapability<?, ?> capability, BlockPos tank, Object side, Operation<Object> original) {
		return original.call(level, capability, tank, side instanceof Direction direction ? AcrossEdges.turn(level, ((BlockEntity) (Object) this).getBlockPos(), tank, direction) : side);
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The search along a line of pipes goes on over an edge in the frame of the pipe it started at, see TurnedPipe.
 * After The Factory Must Grow, which replaces the search with its own.
 */
@Mixin(value = FluidPropagator.class, priority = 1100)
public abstract class FluidPropagatorMixin {
	@WrapOperation(method = "propagateChangedPipe", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private static BlockEntity cubism$pumpAcrossEdge(LevelAccessor level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	/** The pump gets the side in its own frame. */
	@WrapOperation(method = "propagateChangedPipe", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/data/Pair;of(Ljava/lang/Object;Ljava/lang/Object;)Lnet/createmod/catnip/data/Pair;"))
	private static Pair<?, ?> cubism$sideOfPump(Object first, Object second, Operation<Pair<?, ?>> original, @Local(argsOnly = true) LevelAccessor level, @Local(argsOnly = true) BlockPos start) {
		return original.call(first, first instanceof PumpBlockEntity pump && second instanceof Direction side ? AcrossEdges.turn(level, start, pump.getBlockPos(), side) : second);
	}

	@WrapOperation(method = "hasFluidCapability", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockGetter;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private static BlockEntity cubism$tankAcrossEdge(BlockGetter level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	@WrapOperation(method = "hasFluidCapability", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getCapability(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;)Ljava/lang/Object;"))
	private static Object cubism$sideOfTank(Level level, BlockCapability<?, ?> capability, BlockPos tank, Object side, Operation<Object> original, @Local(argsOnly = true) BlockPos pos) {
		return original.call(level, capability, tank, side instanceof Direction direction ? AcrossEdges.turn(level, pos, tank, direction) : side);
	}
}

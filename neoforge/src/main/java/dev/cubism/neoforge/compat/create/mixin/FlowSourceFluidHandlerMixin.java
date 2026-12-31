package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.FlowSource;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.createmod.catnip.math.BlockFace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.BooleanSupplier;

/** The tank at the end of a pipe is found by its own position, so the side of the pipe turns into its frame. */
@Mixin(FlowSource.FluidHandler.class)
public abstract class FlowSourceFluidHandlerMixin extends FlowSource {
	private FlowSourceFluidHandlerMixin(BlockFace location) {
		super(location);
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/capabilities/BlockCapabilityCache;create(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;Ljava/util/function/BooleanSupplier;Ljava/lang/Runnable;)Lnet/neoforged/neoforge/capabilities/BlockCapabilityCache;"))
	private BlockCapabilityCache<?, ?> cubism$sideOfTank(BlockCapability<?, ?> capability, ServerLevel level, BlockPos tank, Object side, BooleanSupplier isValid, Runnable invalidated, Operation<BlockCapabilityCache<?, ?>> original) {
		BlockPos pipe = ((FlowSourceAccessor) this).cubism$location().getPos();
		return original.call(capability, level, tank, AcrossEdges.turn(level, pipe, tank, (Direction) side), isValid, invalidated);
	}
}

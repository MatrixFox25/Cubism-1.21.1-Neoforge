package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltTunnelInteractionHandler;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeltTunnelInteractionHandler.class)
public abstract class BeltTunnelInteractionMixin {
	/** The tunnel that an item comes to takes it, and tests it on its own face. */
	@WrapOperation(method = "flapTunnelsAndCheckIfStuck", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;getMovementFacing()Lnet/minecraft/core/Direction;"))
	private static Direction cubism$wayOfSegment(BeltBlockEntity belt, Operation<Direction> original, @Local(ordinal = 1) int upcoming) {
		return original.call(EdgeBelt.segment(belt, upcoming));
	}
}

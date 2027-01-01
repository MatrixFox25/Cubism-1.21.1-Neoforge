package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltCrusherInteractionHandler;
import com.simibubi.create.content.kinetics.belt.transport.BeltFunnelInteractionHandler;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A funnel on a belt names its side on its own face, so the way of the belt there is that of the segment below. */
@Mixin({BeltFunnelInteractionHandler.class, BeltCrusherInteractionHandler.class})
public abstract class BeltInteractionMixin {
	@WrapOperation(method = {"checkForFunnels", "checkForCrushers"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;getMovementFacing()Lnet/minecraft/core/Direction;"))
	private static Direction cubism$wayOfSegment(BeltBlockEntity belt, Operation<Direction> original, @Local(ordinal = 2) int segment) {
		return original.call(EdgeBelt.segment(belt, segment));
	}
}

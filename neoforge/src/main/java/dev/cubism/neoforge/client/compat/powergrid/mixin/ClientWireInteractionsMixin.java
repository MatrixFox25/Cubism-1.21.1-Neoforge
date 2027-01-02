package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.ClientWireInteractions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The crosshair is on a wire where that shows to the player. */
@Mixin(ClientWireInteractions.class)
public abstract class ClientWireInteractionsMixin {
	@ModifyVariable(method = "getSegment", at = @At("HEAD"), argsOnly = true)
	private static Vec3 cubism$hitInFrameOfWire(Vec3 hit, @Local(argsOnly = true) BlockWireEntity wire) {
		return AcrossEdges.shown(wire.level(), hit, wire.position());
	}

	@WrapOperation(method = "cordInteraction", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$plugWhereSeen(Vec3 hit, Vec3 plug, Operation<Double> original) {
		return original.call(hit, AcrossEdges.shown(Minecraft.getInstance().level, plug, hit));
	}
}

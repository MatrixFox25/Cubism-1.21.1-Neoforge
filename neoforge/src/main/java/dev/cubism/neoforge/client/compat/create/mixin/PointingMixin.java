package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorInteractionHandler;
import com.simibubi.create.content.kinetics.chainConveyor.ChainPackageInteractionHandler;
import dev.cubism.client.CubeFlight;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The view leans over an edge, and the eye with it. What Create picks itself must be what the crosshair is on. */
@Mixin({ChainConveyorInteractionHandler.class, ChainPackageInteractionHandler.class})
public abstract class PointingMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition()Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$pointFromShownEye(LocalPlayer player, Operation<Vec3> original) {
		return CubeFlight.eyePosition(player, 1.0F, original.call(player));
	}
}

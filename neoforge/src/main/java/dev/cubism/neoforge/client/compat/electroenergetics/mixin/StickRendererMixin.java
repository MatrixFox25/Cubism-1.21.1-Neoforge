package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.clamp_meter.ClampMeterRenderer;
import com.george_vi.electroenergetics.content.linemans_stick.LinemansStickRenderer;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A stick in the hand of the player reaches for the wire where that shows. */
@Mixin({LinemansStickRenderer.class, ClampMeterRenderer.class})
public abstract class StickRendererMixin {
	@WrapOperation(method = "renderFirstPerson", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;lerp(FLnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$targetWhereSeen(float partialTicks, Vec3 before, Vec3 now, Operation<Vec3> original) {
		return original.call(partialTicks, EdgePose.seen(before), EdgePose.seen(now));
	}
}

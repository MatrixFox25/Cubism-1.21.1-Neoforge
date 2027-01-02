package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.CircuitLevel;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.ropeway.CarrierPlan;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.liukrast.ropeways.world.level.ropeway.RopewaySavedData;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** A cabin is built with its front along the rope, on the face of its first grip. */
@Mixin(value = CarrierPlan.class, remap = false)
public abstract class CarrierPlanMixin {
	@WrapOperation(method = "of", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;heading(D)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$headingOnFace(RopePath path, double s, Operation<Vec3> original, @Local(argsOnly = true) RopewaySavedData data, @Local(argsOnly = true, ordinal = 0) List<Vec3> grips) {
		return original.call(EdgeRopes.near(((CircuitLevel) data).cubism$level(), path, grips.getFirst()), s);
	}
}

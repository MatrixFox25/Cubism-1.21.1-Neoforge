package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.compat.sable.SableUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Every wire measures the distance of its ends here, for its greatest length and for its cost. */
@Mixin(SableUtils.class)
public abstract class SableUtilsMixin {
	@WrapOperation(method = "projectedDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$distanceAcrossEdge(Vec3 first, Vec3 second, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return original.call(first, AcrossEdges.shown(level, second, first));
	}
}

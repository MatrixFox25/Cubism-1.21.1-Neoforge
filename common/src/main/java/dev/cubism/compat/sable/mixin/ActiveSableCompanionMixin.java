package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.sable.ShipSeams;
import dev.ryanhcode.sable.ActiveSableCompanion;
import net.minecraft.world.level.Level;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sable takes over the distance checks of entities, sounds, sections and more, and all of them measure here. As in the
 * mixins of Cubism that it replaces, a place on another face counts where it shows.
 */
@Mixin(value = ActiveSableCompanion.class, remap = false)
public abstract class ActiveSableCompanionMixin {
	@WrapOperation(method = "distanceSquaredWithSubLevels*", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3dc;distanceSquared(Lorg/joml/Vector3dc;)D"))
	private double cubism$distanceAcrossSeams(Vector3dc a, Vector3dc b, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return original.call(ShipSeams.intoRegionOf(level, a, b), b);
	}

	@WrapOperation(
		method = "rectilinearDistanceWithSubLevels*",
		at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/ActiveSableCompanion;rectilinearDistance(Lorg/joml/Vector3dc;Lorg/joml/Vector3dc;)D")
	)
	private double cubism$boxDistanceAcrossSeams(Vector3dc a, Vector3dc b, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return original.call(ShipSeams.intoRegionOf(level, a, b), b);
	}
}

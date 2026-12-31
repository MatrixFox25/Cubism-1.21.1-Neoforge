package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.sable.ShipSeams;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Balloons, propellers, levitite and gyroscopes ask here for the pull and the air at a place. */
@Mixin(value = DimensionPhysicsData.class, remap = false)
public abstract class DimensionPhysicsDataMixin {
	@ModifyReturnValue(
		method = "getGravity(Lnet/minecraft/world/level/Level;Lorg/joml/Vector3dc;Lorg/joml/Vector3d;)Lorg/joml/Vector3d;",
		at = @At("RETURN")
	)
	private static Vector3d cubism$pullOfCube(Vector3d gravity, @Local(argsOnly = true) Level level, @Local(argsOnly = true) Vector3dc pos) {
		// Without a place, the caller wants the one pull of the level. The engine starts with it.
		Vec3 pull = pos == JOMLConversion.ZERO ? null : ShipSeams.pull(level, pos);
		return pull == null ? gravity : gravity.set(pull.x, pull.y, pull.z).mul(cubism$strength(level));
	}

	private static double cubism$strength(Level level) {
		return DimensionPhysicsData.getGravity(level).length();
	}

	@WrapOperation(method = "getAirPressure", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3dc;y()D"))
	private static double cubism$heightOverCube(Vector3dc pos, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return ShipSeams.airHeight(level, pos);
	}
}

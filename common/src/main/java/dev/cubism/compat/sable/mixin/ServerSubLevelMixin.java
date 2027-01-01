package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.compat.sable.ShipSeams;
import dev.cubism.cube.SeamLayout;
import dev.ryanhcode.sable.companion.math.BoundingBox3dc;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.world.level.Level;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ServerSubLevel.class, remap = false)
public abstract class ServerSubLevelMixin {
	/** Levitite brakes the ship, less the speed that the pull gives it in the step. */
	@WrapOperation(
		method = "prePhysicsTick",
		at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/physics/config/dimension_physics/DimensionPhysicsData;getGravity(Lnet/minecraft/world/level/Level;)Lorg/joml/Vector3d;")
	)
	private Vector3d cubism$pullAtShip(Level level, Operation<Vector3d> original) {
		return DimensionPhysicsData.getGravity(level, ((ServerSubLevel) (Object) this).logicalPose().position());
	}

	/** Sable removes a ship that falls far out of the world. Space has no bottom: its Y goes on under the cube. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/BoundingBox3dc;minY()D"))
	private double cubism$noBottomInSpace(BoundingBox3dc bounds, Operation<Double> original) {
		ServerSubLevel ship = (ServerSubLevel) (Object) this;
		SeamLayout layout = SeamLayout.of(ship.getLevel());
		return layout != null && ShipSeams.region(layout, ship.logicalPose().position()) == SeamLayout.SPACE ? 0.0 : original.call(bounds);
	}
}

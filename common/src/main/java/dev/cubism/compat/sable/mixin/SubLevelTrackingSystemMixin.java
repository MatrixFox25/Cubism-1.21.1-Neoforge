package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.compat.sable.ShipSeams;
import dev.ryanhcode.sable.sublevel.system.SubLevelTrackingSystem;
import net.minecraft.server.level.ServerLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A player gets the ships that it can see across an edge. */
@Mixin(value = SubLevelTrackingSystem.class, remap = false)
public abstract class SubLevelTrackingSystemMixin {
	@Shadow @Final private ServerLevel level;

	@WrapOperation(method = "shouldLoad", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3dc;distanceSquared(DDD)D"))
	private double cubism$rangeAcrossSeams(Vector3dc ship, double x, double y, double z, Operation<Double> original) {
		return original.call(ShipSeams.intoRegionOf(this.level, ship, new Vector3d(x, y, z)), x, y, z);
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.simibubi.create.content.trains.track.BezierConnection$Runtime")
public abstract class BezierRuntimeMixin {
	/** The handles of the curve that comes closest to a quarter of a circle, as a part of its radius. */
	private static final double CUBISM$QUARTER = 4.0 / 3.0 * Math.tan(Math.PI / 8.0);

	@Shadow
	private double radius;

	@Shadow
	private double handleLength;

	/** Create finds the radius of a turn from above, and there a curve over an edge is a line. */
	@Inject(method = "determineHandles", at = @At("HEAD"), cancellable = true)
	private void cubism$quarterCircle(Vec3 end1, Vec3 end2, Vec3 axis1, Vec3 axis2, CallbackInfo ci) {
		if (Math.abs(axis1.y) > 0.999 != Math.abs(axis2.y) > 0.999) {
			this.radius = end1.distanceTo(end2) / Math.sqrt(2.0);
			this.handleLength = this.radius * CUBISM$QUARTER;
			ci.cancel();
		}
	}
}

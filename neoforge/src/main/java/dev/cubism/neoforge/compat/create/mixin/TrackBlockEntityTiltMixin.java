package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlockEntityTilt;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TrackBlockEntityTilt.class)
public abstract class TrackBlockEntityTiltMixin {
	@Shadow
	private TrackBlockEntity blockEntity;

	/** Two slopes that meet at a track are smoothed into one. The heights of two faces are no slope. */
	@Inject(method = "tryApplySmoothing", at = @At("HEAD"), cancellable = true)
	private void cubism$noSlopeOverEdge(CallbackInfo ci) {
		if (this.blockEntity.getConnections().values().stream().anyMatch(curve -> EdgeCurve.motion(curve) != null)) {
			ci.cancel();
		}
	}
}

package dev.cubism.client.compat.distanthorizons.mixin;

import com.seibel.distanthorizons.core.render.CameraZoom;
import dev.cubism.client.SeamClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a spyglass DH gives more detail to the LODs in a cone over storage, from the player in the direction of the view.
 * On the cube the view leaves the face, and the cone then holds LODs that lie somewhere else. The detail there stays by
 * the distance alone.
 */
@Mixin(value = CameraZoom.class, remap = false)
abstract class CameraZoomMixin {
	@Shadow
	public double magnification;

	@Inject(method = "update", at = @At("RETURN"))
	private void cubism$noConeOnCube(CallbackInfo ci) {
		if (SeamClient.layout != null) {
			this.magnification = CameraZoom.NOT_ZOOMED_MAGNIFICATION;
		}
	}
}

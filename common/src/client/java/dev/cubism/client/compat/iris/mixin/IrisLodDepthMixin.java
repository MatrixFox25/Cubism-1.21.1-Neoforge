package dev.cubism.client.compat.iris.mixin;

import dev.cubism.client.compat.distanthorizons.DhFaces;
import net.irisshaders.iris.compat.dh.DHCompatInternal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Iris keeps the depth of the LODs without their water for the pack, and copies it as the water starts to draw. The water of
 * the cube draws once for each face, and a later copy would hold the water of the faces before it.
 */
@Mixin(value = DHCompatInternal.class, remap = false)
abstract class IrisLodDepthMixin {
	@Inject(method = "copyTranslucents", at = @At("HEAD"), cancellable = true)
	private void cubism$copyOnce(int width, int height, CallbackInfo ci) {
		if (DhFaces.laterFace()) {
			ci.cancel();
		}
	}
}

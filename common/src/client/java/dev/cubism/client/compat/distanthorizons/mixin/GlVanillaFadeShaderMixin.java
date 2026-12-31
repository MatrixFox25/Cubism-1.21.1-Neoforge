package dev.cubism.client.compat.distanthorizons.mixin;

import com.seibel.distanthorizons.common.render.openGl.postProcessing.fade.GlDhVanillaFadeShader_neoforge;
import com.seibel.distanthorizons.common.render.openGl.util.GlAbstractShaderRenderer;
import com.seibel.distanthorizons.core.render.RenderParam;
import dev.cubism.client.SeamClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the patched fade shader whether the world is a cube, see {@link dev.cubism.client.compat.distanthorizons.DhFaces#patchShader}. */
@Mixin(value = GlDhVanillaFadeShader_neoforge.class, remap = false)
abstract class GlVanillaFadeShaderMixin extends GlAbstractShaderRenderer {
	@Inject(method = "onApplyUniforms", at = @At("TAIL"))
	private void cubism$addCubeFlag(RenderParam param, CallbackInfo ci) {
		this.shader.trySetUniform(this.shader.tryGetUniformLocation("cubismCube"), SeamClient.layout != null);
	}
}

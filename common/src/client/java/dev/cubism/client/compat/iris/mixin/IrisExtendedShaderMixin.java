package dev.cubism.client.compat.iris.mixin;

import dev.cubism.client.compat.iris.IrisFaceUniforms;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import net.minecraft.client.renderer.ShaderInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gives a folded face the frame of its own face in the program of the pack, see {@link IrisFaceUniforms}. */
@Mixin(ExtendedShader.class)
public abstract class IrisExtendedShaderMixin {
	@Inject(method = "apply", at = @At("RETURN"))
	private void cubism$faceFrame(CallbackInfo ci) {
		IrisFaceUniforms.onSetup(((ShaderInstance) (Object) this).getId());
	}
}

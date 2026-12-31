package dev.cubism.client.compat.iris.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.compat.iris.IrisFaceUniforms;
import net.irisshaders.iris.pipeline.programs.SodiumShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The same as {@link IrisExtendedShaderMixin} for the programs that draw the terrain of Sodium. */
@Mixin(value = SodiumShader.class, remap = false)
public abstract class IrisSodiumShaderMixin {
	@Unique private int cubism$program;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void cubism$keepProgram(CallbackInfo ci, @Local(argsOnly = true) int handle) {
		this.cubism$program = handle;
	}

	@Inject(method = "setupState", at = @At("RETURN"))
	private void cubism$faceFrame(CallbackInfo ci) {
		IrisFaceUniforms.onSetup(this.cubism$program);
	}
}

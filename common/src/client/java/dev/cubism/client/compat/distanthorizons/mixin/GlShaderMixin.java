package dev.cubism.client.compat.distanthorizons.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.seibel.distanthorizons.common.render.openGl.glObject.shader.GlShader;
import dev.cubism.client.compat.distanthorizons.DhFaces;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** DH reads its OpenGL shaders from its jar, not from the resource packs. */
@Mixin(value = GlShader.class, remap = false)
abstract class GlShaderMixin {
	@ModifyReturnValue(method = "loadFile", at = @At("RETURN"))
	private static String cubism$patch(String source, String path, boolean absoluteFilePath) {
		return DhFaces.patchShader(path, source);
	}
}

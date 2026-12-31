package dev.cubism.client.compat.iris.mixin;

import net.irisshaders.iris.gl.framebuffer.GlFramebuffer;
import net.irisshaders.iris.pipeline.programs.ExtendedShader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The buffers that a program of the pack writes before the water, for the planet in the sky. */
@Mixin(value = ExtendedShader.class, remap = false)
public interface IrisSkyBufferAccessor {
	@Accessor("writingToBeforeTranslucent")
	GlFramebuffer cubism$skyBuffer();
}

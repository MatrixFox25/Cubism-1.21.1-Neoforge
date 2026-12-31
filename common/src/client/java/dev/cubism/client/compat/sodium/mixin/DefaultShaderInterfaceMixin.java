package dev.cubism.client.compat.sodium.mixin;

import dev.cubism.client.compat.sodium.FaceLightBlend;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformFloat4v;
import net.caffeinemc.mods.sodium.client.gl.shader.uniform.GlUniformInt;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderOptions;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.DefaultShaderInterface;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ShaderBindingContext;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The uniforms that {@link dev.cubism.client.compat.sodium.TerrainShaderPatch} adds. A shader without the patch has none. */
@Mixin(value = DefaultShaderInterface.class, remap = false)
public abstract class DefaultShaderInterfaceMixin implements FaceLightBlend {
	@Unique private @Nullable GlUniformInt cubism$face;
	@Unique private @Nullable GlUniformFloat4v cubism$camera;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$bindFace(ShaderBindingContext context, ChunkShaderOptions options, CallbackInfo ci) {
		this.cubism$face = context.bindUniformOptional("u_CubismFace", GlUniformInt::new);
		this.cubism$camera = context.bindUniformOptional("u_CubismCamera", GlUniformFloat4v::new);
	}

	@Override
	public void cubism$setFace(int face, float cameraX, float cameraY, float cameraZ, float width) {
		if (this.cubism$face != null && this.cubism$camera != null) {
			this.cubism$face.setInt(face);
			this.cubism$camera.set(new float[] {cameraX, cameraY, cameraZ, width});
		}
	}
}

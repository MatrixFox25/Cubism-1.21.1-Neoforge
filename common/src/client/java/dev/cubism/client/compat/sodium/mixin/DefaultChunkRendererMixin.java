package dev.cubism.client.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.compat.sodium.FaceLightBlend;
import net.caffeinemc.mods.sodium.client.render.chunk.DefaultChunkRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.shader.ChunkShaderInterface;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;
import org.joml.Matrix4fc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = DefaultChunkRenderer.class, remap = false)
public abstract class DefaultChunkRendererMixin {
	/** The program is bound here, and one program draws every face. */
	@WrapOperation(
		method = "render",
		at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/shader/ChunkShaderInterface;setModelViewMatrix(Lorg/joml/Matrix4fc;)V")
	)
	private void cubism$setFace(ChunkShaderInterface shader, Matrix4fc modelView, Operation<Void> original, @Local(argsOnly = true) CameraTransform camera) {
		original.call(shader, modelView);
		if (shader instanceof FaceLightBlend blend) {
			FaceLightBlend.bind(blend, camera);
		}
	}
}

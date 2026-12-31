package dev.cubism.client.compat.iris.mixin;

import com.seibel.distanthorizons.api.objects.math.DhApiVec3f;
import dev.cubism.client.compat.iris.IrisFaceUniforms;
import net.irisshaders.iris.compat.dh.IrisLodRenderProgram;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With a shader pack, Iris draws the LODs of Distant Horizons with its own programs, and takes the matrix from the camera
 * face. Each face gets its turn here, and the frame of the face as in {@link IrisFaceUniforms}.
 */
@Mixin(value = IrisLodRenderProgram.class, remap = false)
abstract class IrisLodProgramMixin {
	@Shadow @Final private int id;
	@Shadow @Final public int modelViewUniform;
	@Shadow @Final public int modelViewInverseUniform;
	@Shadow @Final public int normalMatrix3fUniform;
	@Unique private final Matrix4f cubism$modelView = new Matrix4f();
	@Unique private IrisFaceUniforms.@Nullable Values cubism$cameraFace;
	/** The motion of the face that the program holds the values of, or null for the camera face. */
	@Unique private int @Nullable [] cubism$face;

	@Shadow
	public abstract void setUniform(int index, Matrix4fc matrix);

	@Shadow
	public abstract void setUniform(int index, Matrix3f matrix);

	@Inject(method = "fillUniformData", at = @At("RETURN"))
	private void cubism$keepCameraFace(Matrix4fc projection, Matrix4fc modelView, int worldYOffset, float partialTicks, CallbackInfo ci) {
		this.cubism$modelView.set(modelView);
		this.cubism$cameraFace = IrisFaceUniforms.motion() == null ? null : new IrisFaceUniforms.Values(this.id);
		this.cubism$face = null;
	}

	/** Here and not above: Iris fills the values once for both passes of the shadows, and each pass draws every face. */
	@Inject(method = "setModelPos", at = @At("HEAD"))
	private void cubism$turnToFace(DhApiVec3f position, CallbackInfo ci) {
		int[] motion = IrisFaceUniforms.motion();
		if (motion == null || motion == this.cubism$face || this.cubism$cameraFace == null) {
			return;
		}
		this.cubism$face = motion;
		Matrix4f turned = new Matrix4f(this.cubism$modelView).mul(IrisFaceUniforms.turn(motion));
		Matrix4f inverse = new Matrix4f(turned).invert();
		this.setUniform(this.modelViewUniform, turned);
		this.setUniform(this.modelViewInverseUniform, inverse);
		this.setUniform(this.normalMatrix3fUniform, inverse.transpose3x3(new Matrix3f()));
		this.cubism$cameraFace.apply();
	}
}

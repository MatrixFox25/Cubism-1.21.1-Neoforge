package dev.cubism.client.compat.distanthorizons.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import com.seibel.distanthorizons.common.render.openGl.GlDhMetaRenderer_neoforge;
import com.seibel.distanthorizons.common.render.openGl.glObject.shader.GlShaderProgram;
import com.seibel.distanthorizons.common.render.openGl.terrain.GlDhTerrainShaderProgram_neoforge;
import com.seibel.distanthorizons.core.render.RenderParam;
import dev.cubism.client.compat.distanthorizons.DhFaces;
import dev.cubism.client.render.FaceLightmaps;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Gives the terrain shader the matrix, the region and the light of the face that draws, see {@link DhFaces#patchShader}.
 * DH sets its uniforms once for a frame, and the faces draw one after the other.
 */
@Mixin(value = GlDhTerrainShaderProgram_neoforge.class, remap = false)
abstract class GlTerrainShaderMixin extends GlShaderProgram {
	@Shadow
	public int uCombinedMatrix;
	@Unique
	private int cubism$region, cubism$wedge, cubism$camera, cubism$face;
	@Unique
	private boolean cubism$found;

	private GlTerrainShaderMixin() {
		super(null, null, (String) null);
	}

	@Inject(method = "render", at = @At("HEAD"))
	private void cubism$beginFace(RenderParam param, EDhApiTerrainRenderPass pass, IDhApiReadOnlyList<?> buffers, CallbackInfo ci) {
		if (!this.cubism$found) {
			this.cubism$region = this.tryGetUniformLocation("cubismRegion");
			this.cubism$wedge = this.tryGetUniformLocation("cubismWedge");
			this.cubism$camera = this.tryGetUniformLocation("cubismCamera");
			this.cubism$face = this.tryGetUniformLocation("cubismFace");
			this.cubism$found = true;
		}
		this.bind();
		this.setUniform(this.uCombinedMatrix, param.dhMvmProjMatrix);
		GL20.glUniform4fv(this.cubism$region, DhFaces.region());
		GL20.glUniform3fv(this.cubism$wedge, DhFaces.wedge());
		GL20.glUniform4fv(this.cubism$camera, DhFaces.cameraInFace());
		GL20.glUniform1i(this.cubism$face, DhFaces.face());
		if (DhFaces.face() >= 0) {
			RenderSystem.activeTexture(GL13.GL_TEXTURE0);
			FaceLightmaps.bindTexture();
		}
	}

	/** The other shaders of DH read a lightmap with one row of light, that of the camera. */
	@Inject(method = "render", at = @At("RETURN"))
	private void cubism$endFace(RenderParam param, EDhApiTerrainRenderPass pass, IDhApiReadOnlyList<?> buffers, CallbackInfo ci) {
		if (DhFaces.face() >= 0) {
			GlDhMetaRenderer_neoforge.INSTANCE.bindLightmap(param.lightmap);
		}
	}
}

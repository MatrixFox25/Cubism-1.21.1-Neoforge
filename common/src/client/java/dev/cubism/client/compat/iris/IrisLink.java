package dev.cubism.client.compat.iris;

import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.client.compat.iris.mixin.IrisSkyBufferAccessor;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.gl.blending.DepthColorStorage;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.pipeline.programs.ShaderKey;
import net.irisshaders.iris.shadows.ShadowRenderingState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** What the rest of the mod asks of Iris. Only load this class when Iris is present. */
public final class IrisLink {
	private IrisLink() {}

	public static boolean shadowsActive() {
		return ShadowRenderingState.areShadowsCurrentlyBeingRendered();
	}

	/** Some packs want the rain in the depth buffer. Iris asks the vanilla method for it, which the rain of the cube replaces. */
	public static boolean rainWritesDepth() {
		WorldRenderingPipeline pipeline = Iris.getPipelineManager().getPipelineNullable();
		return pipeline != null && pipeline.shouldWriteRainAndSnowToDepthBuffer();
	}

	/**
	 * Draws a bound mesh into the color buffer that the sky program of the pack writes, with a shader of this mod. The pack
	 * has no program that could place or shade the planet, and Iris lets a shader that it does not know write nothing.
	 */
	public static void drawIntoSky(VertexBuffer mesh, Matrix4f turn, Matrix4f projection, ShaderInstance shader) {
		if (!(Iris.getPipelineManager().getPipelineNullable() instanceof IrisRenderingPipeline pipeline) || !pipeline.shouldOverrideShaders()) {
			return;
		}
		shader.setDefaultUniforms(VertexFormat.Mode.TRIANGLES, turn, projection, Minecraft.getInstance().getWindow());
		shader.apply();
		DepthColorStorage.unlockDepthColor();
		if (pipeline.getShaderMap().getShader(ShaderKey.SKY_BASIC_COLOR) instanceof IrisSkyBufferAccessor sky) {
			sky.cubism$skyBuffer().bind();
		} else {
			pipeline.bindDefault();
		}
		// The sky program can write data into more buffers than the color, and this shader has no values for them.
		int buffers = GL11.glGetInteger(GL20.GL_MAX_DRAW_BUFFERS);
		for (int i = 1; i < buffers; i++) {
			GL30.glColorMaski(i, false, false, false, false);
		}
		mesh.draw();
		for (int i = 1; i < buffers; i++) {
			GL30.glColorMaski(i, true, true, true, true);
		}
		shader.clear();
		Minecraft.getInstance().getMainRenderTarget().bindWrite(false);
	}
}

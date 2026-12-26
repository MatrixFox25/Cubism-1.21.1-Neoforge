package dev.cubism.spike;

import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * THROWAWAY (Phase 4): draws the sections of the EAST face turned onto the side of the cube, as seen from the UP face.
 * The sections are vanilla render sections outside the view area, drawn from NeoForge render stage events.
 */
public final class TurnedFaceRenderer {
	private static final List<SectionRenderDispatcher.RenderSection> SECTIONS = new ArrayList<>();
	public static boolean draw = true;
	public static int drawn;
	public static long drawNanos;

	public static int compiledCount() {
		int count = 0;
		for (var section : SECTIONS) {
			if (section.getCompiled() != SectionRenderDispatcher.CompiledSection.UNCOMPILED) {
				count++;
			}
		}
		return count;
	}

	public static int sectionCount() {
		return SECTIONS.size();
	}

	/** Compiles the neighbor sections with the vanilla compiler. Translucent quads sort for the camera of this moment. */
	public static void compile() {
		Minecraft minecraft = Minecraft.getInstance();
		SectionRenderDispatcher dispatcher = minecraft.levelRenderer.getSectionRenderDispatcher();
		SECTIONS.forEach(SectionRenderDispatcher.RenderSection::releaseBuffers);
		SECTIONS.clear();
		Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
		Vec3 before = dispatcher.getCameraPosition();
		// The camera as the neighbor face sees it.
		dispatcher.setCamera(transform(Spike.LAYOUT.motion(Spike.UP, Spike.EAST), camera));
		int[] range = Spike.neighborChunkRange();
		RenderRegionCache cache = new RenderRegionCache();
		for (int x = range[0] + 1; x < range[1]; x++) {
			for (int z = range[2] + 1; z < range[3]; z++) {
				for (int y = 0; y <= 6; y++) {
					// Index -1 keeps the section out of the occlusion graph of the view area.
					var section = dispatcher.new RenderSection(-1, x * 16, y * 16, z * 16);
					section.compileSync(cache);
					SECTIONS.add(section);
				}
			}
		}
		dispatcher.setCamera(before);
	}

	private static Vec3 transform(int[] m, Vec3 p) {
		return new Vec3(
			m[0] * p.x + m[1] * p.y + m[2] * p.z + m[9],
			m[3] * p.x + m[4] * p.y + m[5] * p.z + m[10],
			m[6] * p.x + m[7] * p.y + m[8] * p.z + m[11]
		);
	}

	public static void onStage(RenderLevelStageEvent event) {
		RenderType type;
		var stage = event.getStage();
		if (stage == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
			type = RenderType.solid();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS) {
			type = RenderType.cutoutMipped();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			type = RenderType.cutout();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) {
			type = RenderType.translucent();
		} else {
			return;
		}
		if (!draw || SECTIONS.isEmpty()) {
			return;
		}
		long start = System.nanoTime();
		if (type == RenderType.solid()) {
			drawn = 0;
		}
		int[] m = Spike.LAYOUT.motion(Spike.EAST, Spike.UP);
		Matrix4f rotation = new Matrix4f(
			m[0], m[3], m[6], 0,
			m[1], m[4], m[7], 0,
			m[2], m[5], m[8], 0,
			0, 0, 0, 1
		);
		Matrix4f modelView = new Matrix4f(event.getModelViewMatrix()).mul(rotation);
		Vec3 camera = event.getCamera().getPosition();
		type.setupRenderState();
		ShaderInstance shader = com.mojang.blaze3d.systems.RenderSystem.getShader();
		shader.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView, event.getProjectionMatrix(), Minecraft.getInstance().getWindow());
		shader.apply();
		Uniform offset = shader.CHUNK_OFFSET;
		for (var section : SECTIONS) {
			if (section.getCompiled().isEmpty(type)) {
				continue;
			}
			BlockPos origin = section.getOrigin();
			Vec3 moved = transform(m, Vec3.atLowerCornerOf(origin));
			Vec3 far = transform(m, Vec3.atLowerCornerOf(origin).add(16, 16, 16));
			if (!event.getFrustum().isVisible(new AABB(moved, far))) {
				continue;
			}
			// The shader adds the offset before the model view matrix, so the offset is turned back into section axes.
			Vec3 rel = moved.subtract(camera);
			offset.set(
				(float) (m[0] * rel.x + m[3] * rel.y + m[6] * rel.z),
				(float) (m[1] * rel.x + m[4] * rel.y + m[7] * rel.z),
				(float) (m[2] * rel.x + m[5] * rel.y + m[8] * rel.z)
			);
			offset.upload();
			VertexBuffer buffer = section.getBuffer(type);
			buffer.bind();
			buffer.draw();
			drawn++;
		}
		offset.set(0.0F, 0.0F, 0.0F);
		shader.clear();
		VertexBuffer.unbind();
		type.clearRenderState();
		drawNanos += System.nanoTime() - start;
	}
}

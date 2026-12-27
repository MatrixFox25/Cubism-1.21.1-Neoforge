package dev.cubism.neoforge.client;

import org.joml.Quaternionf;
import org.joml.Matrix3f;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LevelRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.CubismMod;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.clientmixin.LevelRendererAccessor;
import dev.cubism.neoforge.clientmixin.ViewAreaInvoker;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the chunks of the faces next to the one the camera is on, turned down the sides of the cube. The sections are
 * vanilla render sections outside the view area, built by the vanilla compiler.
 */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class TurnedFaces {
	/** Time that building sections may take in one frame, in nanoseconds. At least one is built. */
	private static final long BUILD_BUDGET = 4_000_000L;

	/**
	 * This close to a diagonal the sections of the face of the camera are built here too. At a crossing the view area of
	 * vanilla starts over on the new face, and the old face becomes a neighbor. Both then show from here at once.
	 */
	private static final double CROSSING_REACH = 40.0;

	private static final Long2ObjectMap<SectionRenderDispatcher.RenderSection> SECTIONS = new Long2ObjectOpenHashMap<>();
	private static final LongSet DIRTY = new LongOpenHashSet();
	private static ClientLevel level;
	private static SeamLayout layout;
	private static SectionRenderDispatcher dispatcher;
	/** The face of the camera, or -1 where nothing is turned: no cube, or space. */
	private static int home = -1;
	public static int drawn;
	private static int drawnBodies;

	private TurnedFaces() {
	}

	/** For the scripted client run. */
	public static String describe() {
		var faces = new java.util.TreeMap<String, Integer>();
		if (level != null && layout != null) {
			for (LevelChunk chunk : ((SeamChunks) level.getChunkSource()).cubism$chunks()) {
				int face = SeamInteraction.regionFace(layout, chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ());
				faces.merge(face < 0 || face >= SeamLayout.FACES.length ? "other" : SeamLayout.FACES[face].getName(), 1, Integer::sum);
			}
		}
		return "home " + home + " chunks " + faces + " sections " + SECTIONS.size() + " dirty " + DIRTY.size() + " drawn " + drawn + " bodies " + drawnBodies;
	}

	public static void setDirty(int x, int y, int z) {
		long key = SectionPos.asLong(x, y, z);
		if (SECTIONS.containsKey(key)) {
			DIRTY.add(key);
		}
	}

	private static void clear() {
		SECTIONS.values().forEach(SectionRenderDispatcher.RenderSection::releaseBuffers);
		SECTIONS.clear();
		DIRTY.clear();
		home = -1;
	}

	/** Finds the sections to draw: those with blocks, in the loaded chunks of the faces next to the camera. */
	@SubscribeEvent
	public static void onTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		SectionRenderDispatcher now = minecraft.level == null ? null : minecraft.levelRenderer.getSectionRenderDispatcher();
		if (minecraft.level != level || now != dispatcher) {
			clear();
			level = minecraft.level;
			dispatcher = now;
		}
		layout = level == null || now == null ? null : SeamLayout.of(level);
		if (layout == null) {
			return;
		}
		Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
		int face = SeamInteraction.regionFace(layout, camera.x, camera.z);
		home = face >= 0 && face < SeamLayout.FACES.length ? face : -1;
		boolean crossing = home >= 0 && nearEdge(camera);
		LongSet wanted = new LongOpenHashSet();
		if (home >= 0) {
			for (LevelChunk chunk : ((SeamChunks) level.getChunkSource()).cubism$chunks()) {
				ChunkPos pos = chunk.getPos();
				int other = SeamInteraction.regionFace(layout, pos.getMiddleBlockX(), pos.getMiddleBlockZ());
				if (other < 0 || other >= SeamLayout.FACES.length || !(other == home ? crossing : layout.sharesSeam(home, other))) {
					continue;
				}
				for (int i = 0; i < chunk.getSections().length; i++) {
					if (!chunk.getSections()[i].hasOnlyAir()) {
						int y = level.getSectionYFromSectionIndex(i);
						long key = SectionPos.asLong(pos.x, y, pos.z);
						wanted.add(key);
						if (!SECTIONS.containsKey(key)) {
							// Index -1 keeps the section out of the occlusion graph of the view area.
							SECTIONS.put(key, dispatcher.new RenderSection(-1, pos.x << 4, y << 4, pos.z << 4));
							DIRTY.add(key);
						}
					}
				}
			}
		}
		var iterator = SECTIONS.long2ObjectEntrySet().iterator();
		while (iterator.hasNext()) {
			var entry = iterator.next();
			if (!wanted.contains(entry.getLongKey())) {
				entry.getValue().releaseBuffers();
				DIRTY.remove(entry.getLongKey());
				iterator.remove();
			}
		}
	}

	private static boolean nearEdge(Vec3 camera) {
		double over = camera.y - layout.centerY - Math.max(Math.abs(camera.x - layout.offsetX(home)), Math.abs(camera.z));
		return over < CROSSING_REACH;
	}

	private static void build(Vec3 camera) {
		if (DIRTY.isEmpty()) {
			return;
		}
		List<Long> order = new ArrayList<>(DIRTY);
		// The face of the camera shows from the view area for now, so its sections wait for those of the neighbors.
		order.sort(java.util.Comparator.comparing(key -> {
			BlockPos origin = SECTIONS.get((long) key).getOrigin();
			return SeamInteraction.regionFace(layout, origin.getX() + 8, origin.getZ() + 8) == home;
		}));
		RenderRegionCache cache = new RenderRegionCache();
		Vec3 before = dispatcher.getCameraPosition();
		long start = System.nanoTime();
		for (long key : order) {
			SectionRenderDispatcher.RenderSection section = SECTIONS.get(key);
			DIRTY.remove(key);
			int face = SeamInteraction.regionFace(layout, section.getOrigin().getX() + 8, section.getOrigin().getZ() + 8);
			// Translucent quads sort for the camera as the face of the section sees it.
			dispatcher.setCamera(SeamInteraction.move(layout.motion(home, face), camera));
			section.compileSync(cache);
			if (System.nanoTime() - start > BUILD_BUDGET) {
				break;
			}
		}
		dispatcher.setCamera(before);
	}

	@SubscribeEvent
	public static void onStage(RenderLevelStageEvent event) {
		var stage = event.getStage();
		if (stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES && home >= 0 && layout != null && Minecraft.getInstance().level == level) {
			drawBodies(event);
			return;
		}
		RenderType type;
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
		if (home < 0 || layout == null || Minecraft.getInstance().level != level) {
			return;
		}
		Vec3 camera = event.getCamera().getPosition();
		int now = SeamInteraction.regionFace(layout, camera.x, camera.z);
		// A crossing between two ticks: the frame would draw the faces around the face the camera left.
		if (now >= 0 && now < SeamLayout.FACES.length) {
			home = now;
		}
		if (type == RenderType.solid()) {
			drawn = 0;
			build(camera);
		}
		if (SECTIONS.isEmpty()) {
			return;
		}
		// Vanilla fog is a cylinder in the axes of the section, which lies on its side on a turned face. A sphere does not.
		FogShape shape = RenderSystem.getShaderFogShape();
		RenderSystem.setShaderFogShape(FogShape.SPHERE);
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			if (face == home || layout.sharesSeam(home, face)) {
				draw(event, type, camera, face);
			}
		}
		RenderSystem.setShaderFogShape(shape);
	}

	/** The entities and block entities of the neighbor faces, each drawn about the place where it shows. */
	private static void drawBodies(RenderLevelStageEvent event) {
		Minecraft minecraft = Minecraft.getInstance();
		float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera().getPosition();
		PoseStack pose = event.getPoseStack();
		var buffers = minecraft.renderBuffers().bufferSource();
		var entities = minecraft.getEntityRenderDispatcher();
		for (Entity entity : level.entitiesForRendering()) {
			int[] m = turn(entity.getX(), entity.getZ());
			if (m == null) {
				continue;
			}
			Vec3 moved = SeamInteraction.move(m, entity.getPosition(partial));
			if (!event.getFrustum().isVisible(new AABB(moved, moved).inflate(4.0))) {
				continue;
			}
			pose.pushPose();
			pose.translate(moved.x - camera.x, moved.y - camera.y, moved.z - camera.z);
			pose.mulPose(rotation(m));
			entities.render(entity, 0.0, 0.0, 0.0, Mth.lerp(partial, entity.yRotO, entity.getYRot()), partial, pose, buffers,
				entities.getPackedLightCoords(entity, partial));
			pose.popPose();
			drawnBodies++;
		}
		for (LevelChunk chunk : ((SeamChunks) level.getChunkSource()).cubism$chunks()) {
			if (chunk.getBlockEntities().isEmpty()) {
				continue;
			}
			int[] m = turn(chunk.getPos().getMiddleBlockX(), chunk.getPos().getMiddleBlockZ());
			if (m == null) {
				continue;
			}
			for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
				drawBlockEntity(event, m, blockEntity, partial, pose, buffers);
			}
		}
		buffers.endBatch();
	}

	private static <T extends BlockEntity> void drawBlockEntity(RenderLevelStageEvent event, int[] m, T blockEntity, float partial,
			PoseStack pose, MultiBufferSource buffers) {
		var renderer = Minecraft.getInstance().getBlockEntityRenderDispatcher().getRenderer(blockEntity);
		BlockPos pos = blockEntity.getBlockPos();
		Vec3 corner = SeamInteraction.move(m, Vec3.atLowerCornerOf(pos));
		if (renderer == null || !blockEntity.getType().isValid(blockEntity.getBlockState())
			|| !event.getFrustum().isVisible(new AABB(corner, corner).inflate(2.0))) {
			return;
		}
		Vec3 camera = event.getCamera().getPosition();
		pose.pushPose();
		pose.translate(corner.x - camera.x, corner.y - camera.y, corner.z - camera.z);
		pose.mulPose(rotation(m));
		renderer.render(blockEntity, partial, pose, buffers, FaceLightmaps.tag(LevelRenderer.getLightColor(level, pos), pos), OverlayTexture.NO_OVERLAY);
		pose.popPose();
		drawnBodies++;
	}

	/** The motion from the face at a storage position into the face of the camera, or null if nothing there is turned. */
	private static int @Nullable [] turn(double x, double z) {
		int face = SeamInteraction.regionFace(layout, x, z);
		return face < 0 || face >= SeamLayout.FACES.length || !layout.sharesSeam(home, face) ? null : layout.motion(face, home);
	}

	private static Quaternionf rotation(int[] m) {
		return new Quaternionf().setFromNormalized(new Matrix3f(m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]));
	}

	/** Whether the view area of vanilla has built the section at a position of the camera face. */
	private static boolean shownByVanilla(BlockPos origin) {
		var viewArea = ((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).cubism$viewArea();
		if (viewArea == null) {
			return false;
		}
		var section = ((ViewAreaInvoker) viewArea).cubism$sectionAt(origin);
		// A section past the view area shows nowhere in vanilla, and it should not show here only near an edge.
		return section == null || !section.getOrigin().equals(origin)
			|| section.getCompiled() != SectionRenderDispatcher.CompiledSection.UNCOMPILED;
	}

	private static void draw(RenderLevelStageEvent event, RenderType type, Vec3 camera, int face) {
		int[] m = layout.motion(face, home);
		Matrix4f rotation = new Matrix4f(
			m[0], m[3], m[6], 0,
			m[1], m[4], m[7], 0,
			m[2], m[5], m[8], 0,
			0, 0, 0, 1
		);
		Matrix4f modelView = new Matrix4f(event.getModelViewMatrix()).mul(rotation);
		type.setupRenderState();
		ShaderInstance shader = RenderSystem.getShader();
		shader.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView, event.getProjectionMatrix(), Minecraft.getInstance().getWindow());
		shader.apply();
		Uniform offset = shader.CHUNK_OFFSET;
		for (var section : SECTIONS.values()) {
			BlockPos origin = section.getOrigin();
			if (SeamInteraction.regionFace(layout, origin.getX() + 8, origin.getZ() + 8) != face || section.getCompiled().isEmpty(type)
				|| face == home && shownByVanilla(origin)) {
				continue;
			}
			Vec3 moved = SeamInteraction.move(m, Vec3.atLowerCornerOf(origin));
			Vec3 far = SeamInteraction.move(m, Vec3.atLowerCornerOf(origin).add(16, 16, 16));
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
	}
}

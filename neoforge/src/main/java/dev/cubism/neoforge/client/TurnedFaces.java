package dev.cubism.neoforge.client;

import com.mojang.blaze3d.shaders.FogShape;
import com.mojang.blaze3d.shaders.Uniform;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.CubismMod;
import dev.cubism.client.SeamClient;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.clientmixin.LevelRendererAccessor;
import dev.cubism.neoforge.clientmixin.ViewAreaInvoker;
import dev.cubism.seam.SeamInteraction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.chunk.RenderRegionCache;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/**
 * Draws the chunks of the faces next to the one the camera is on, turned down the sides of the cube. The sections are
 * vanilla render sections outside the view area, built by the vanilla compiler.
 */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class TurnedFaces {
	/** Time that handing sections to the compile threads may take in one frame, in nanoseconds. At least one is handed over. */
	private static final long BUILD_BUDGET = 2_000_000L;

	/** More tasks than this in the queue of the compile threads would hold back the sections of the face of the camera. */
	private static final int QUEUE_LIMIT = 48;

	/** Water this close to the camera sorts again when the camera moves, as in vanilla, and at most this many sections a frame. */
	private static final double SORT_REACH = 48.0;
	private static final int SORTS_PER_FRAME = 15;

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
	/** The region of the camera, a face or space, or -1 where nothing is turned. */
	private static int home = -1;
	/** The camera in the frame of each region, or null for a region that does not show. The compile threads read it. */
	private static volatile Vec3[] cameras = new Vec3[SeamLayout.SPACE + 1];
	private static Vec3 lastSort = Vec3.ZERO;
	/** Sections that show under ground of the camera face that did not arrive yet, see {@link #groundMissing}. */
	private static final LongSet UNDER_MISSING = new LongOpenHashSet();
	private static boolean markingAcross;
	private static final int[][] NO_RANGES = new int[0][];
	private static final Long2ObjectMap<int[][]> ACROSS = new Long2ObjectOpenHashMap<>();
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
		markAcross(x, y, z);
	}

	/**
	 * Marks the sections across the seam of a dirty section dirty too, because they mesh against its blocks and light. A
	 * section can be built before the chunk across the edge arrives, and it then kept the wrong sides and shade. The guard
	 * stops the marks from bouncing back across the seam.
	 */
	private static void markAcross(int x, int y, int z) {
		if (markingAcross || layout == null || Minecraft.getInstance().level != level) {
			return;
		}
		// Light updates mark the same sections many times while chunks load, and the ranges depend only on the position.
		int[][] ranges = ACROSS.computeIfAbsent(SectionPos.asLong(x, y, z), key -> rangesAcross(x, y, z));
		if (ranges.length == 0) {
			return;
		}
		markingAcross = true;
		try {
			for (int[] range : ranges) {
				if (range == null) {
					continue;
				}
				for (int i = range[0]; i <= range[3]; i++) {
					for (int j = range[1]; j <= range[4]; j++) {
						for (int k = range[2]; k <= range[5]; k++) {
							Minecraft.getInstance().levelRenderer.setSectionDirty(i, j, k);
						}
					}
				}
			}
		} finally {
			markingAcross = false;
		}
	}

	/** Per owner face, the min and max section coordinates on each axis, or no ranges for a section with none. */
	private static int[][] rangesAcross(int sectionX, int sectionY, int sectionZ) {
		int minX = SectionPos.sectionToBlockCoord(sectionX) - 1;
		int minY = SectionPos.sectionToBlockCoord(sectionY) - 1;
		int minZ = SectionPos.sectionToBlockCoord(sectionZ) - 1;
		int[] owner = new int[3];
		int corners = 0;
		for (int corner = 0; corner < 8; corner++) {
			if (outside(minX + ((corner & 1) != 0 ? 17 : 0), minY + ((corner & 2) != 0 ? 17 : 0), minZ + ((corner & 4) != 0 ? 17 : 0), owner)) {
				corners++;
			}
		}
		// The wedge and the box are convex, so with all corners inside the wedge the whole box is. With all corners and the
		// center outside, the whole section is outside its wedge and draws nothing.
		if (corners == 0 || corners == 8 && outside(minX + 9, minY + 9, minZ + 9, owner)) {
			return NO_RANGES;
		}
		int[][] ranges = new int[SeamLayout.FACES.length][];
		for (int dx = 0; dx <= 17; dx++) {
			for (int dy = 0; dy <= 17; dy++) {
				boolean side = dx == 0 || dx == 17 || dy == 0 || dy == 17;
				for (int dz = 0; dz <= 17; dz += side ? 1 : 17) {
					if (!outside(minX + dx, minY + dy, minZ + dz, owner)) {
						continue;
					}
					int face = layout.regionOfX(owner[0]);
					if (face >= ranges.length) {
						continue;
					}
					int[] range = ranges[face];
					if (range == null) {
						range = ranges[face] = new int[] {Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE, Integer.MIN_VALUE};
					}
					for (int axis = 0; axis < 3; axis++) {
						int section = SectionPos.blockToSectionCoord(owner[axis]);
						range[axis] = Math.min(range[axis], section);
						range[axis + 3] = Math.max(range[axis + 3], section);
					}
				}
			}
		}
		return ranges;
	}

	/** True when a storage position is outside its wedge, with the position of the real block in {@code owner}. */
	private static boolean outside(int x, int y, int z, int[] owner) {
		return layout.ownerStorage(x, y, z, owner) && (owner[0] != x || owner[1] != y || owner[2] != z);
	}

	/** The camera that the translucent quads of a section sort by: the camera in the frame of its face. */
	public static Vec3 sortCamera(Vec3 camera, BlockPos origin) {
		SeamLayout now = layout;
		if (now == null) {
			return camera;
		}
		Vec3 inFace = cameras[now.regionOfX(origin.getX())];
		return inFace != null ? inFace : camera;
	}

	/**
	 * Vanilla draws its sections where they are stored, which is right only on the face of the camera. On a small cube the
	 * strips of two faces lie close together, and a large view distance reaches into the next one.
	 */
	public static void hideOtherFaces(List<SectionRenderDispatcher.RenderSection> visible, Vec3 camera) {
		SeamLayout now = SeamLayout.of(Minecraft.getInstance().level);
		if (now != null) {
			int face = now.regionOfX(Mth.floor(camera.x));
			visible.removeIf(section -> now.regionOfX(section.getOrigin().getX()) != face);
		}
	}

	/** Whether a face shows from the camera, apart from the face of the camera itself. */
	private static boolean shows(int face, Vec3 camera) {
		if (face < 0 || face >= SeamLayout.FACES.length || face == home || SeamClient.faceHidden(layout, camera, face)) {
			return false;
		}
		// The opposite face shares no edge with this one. It shows only near the core, on a small cube or from far out.
		return home == SeamLayout.SPACE || layout.sharesSeam(home, face)
			|| SeamClient.seesOpposite(layout, camera, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16.0);
	}

	/** Finds the region of the camera and the camera in the frame of each face that shows. */
	private static void place(Vec3 camera) {
		int now = SeamInteraction.regionFace(layout, camera.x, camera.z);
		// A crossing between two ticks: the frame would draw the faces around the face the camera left.
		home = now >= 0 && now <= SeamLayout.SPACE ? now : -1;
		Vec3[] next = new Vec3[SeamLayout.SPACE + 1];
		if (home >= 0) {
			for (int face = 0; face < SeamLayout.FACES.length; face++) {
				if (face == home || shows(face, camera)) {
					next[face] = SeamInteraction.move(layout.motion(home, face), camera);
				}
			}
		}
		cameras = next;
	}

	private static void clear() {
		SECTIONS.values().forEach(SectionRenderDispatcher.RenderSection::releaseBuffers);
		SECTIONS.clear();
		DIRTY.clear();
		UNDER_MISSING.clear();
		ACROSS.clear();
		cameras = new Vec3[SeamLayout.SPACE + 1];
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
		place(camera);
		boolean crossing = home >= 0 && home < SeamLayout.FACES.length && nearEdge(camera);
		UNDER_MISSING.clear();
		LongSet wanted = new LongOpenHashSet();
		if (home >= 0) {
			for (LevelChunk chunk : ((SeamChunks) level.getChunkSource()).cubism$chunks()) {
				ChunkPos pos = chunk.getPos();
				int other = SeamInteraction.regionFace(layout, pos.getMiddleBlockX(), pos.getMiddleBlockZ());
				if (other != home && !shows(other, camera)) {
					continue;
				}
				for (int i = 0; i < chunk.getSections().length; i++) {
					if (!chunk.getSections()[i].hasOnlyAir()) {
						int y = level.getSectionYFromSectionIndex(i);
						if (other == home && !crossing && !belowVanilla(camera, y << 4)) {
							continue;
						}
						long key = SectionPos.asLong(pos.x, y, pos.z);
						wanted.add(key);
						if (other != home && groundMissing(camera, pos.x, y, pos.z, other)) {
							UNDER_MISSING.add(key);
						}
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

	/**
	 * True when a section of another face shows in a chunk column of the camera face that the server sends but the client
	 * does not have yet. The terrain of the other face shows below that ground, and showed through the hole while it loads.
	 */
	private static boolean groundMissing(Vec3 camera, int x, int y, int z, int face) {
		if (home >= SeamLayout.FACES.length) {
			return false;
		}
		Vec3 shown = SeamInteraction.move(layout.motion(face, home), new Vec3((x << 4) + 8, (y << 4) + 8, (z << 4) + 8));
		int shownX = SectionPos.blockToSectionCoord(Mth.floor(shown.x));
		int shownZ = SectionPos.blockToSectionCoord(Mth.floor(shown.z));
		// The chunks at the rim of the square may never come.
		int radius = Math.max(2, Minecraft.getInstance().options.getEffectiveRenderDistance()) - 1;
		return layout.regionOfX(Mth.floor(shown.x)) == home
			&& ChunkTrackingView.isInViewDistance(SectionPos.blockToSectionCoord(Mth.floor(camera.x)), SectionPos.blockToSectionCoord(Mth.floor(camera.z)), radius, shownX, shownZ)
			&& level.getChunkSource().getChunk(shownX, shownZ, ChunkStatus.FULL, false) == null;
	}

	private record Waiting(long key, double order) {}

	/** Hands the sections that wait to the compile threads of vanilla, the nearest first. */
	private static void build(Vec3 camera) {
		if (DIRTY.isEmpty() || dispatcher.getToBatchCount() >= QUEUE_LIMIT) {
			return;
		}
		List<Waiting> order = new ArrayList<>(DIRTY.size());
		for (long key : DIRTY) {
			SectionRenderDispatcher.RenderSection section = SECTIONS.get(key);
			int face = layout.regionOfX(section.getOrigin().getX());
			Vec3 seen = cameras[face];
			if (seen == null) {
				continue;
			}
			double distance = section.getOrigin().getCenter().add(7.5, 7.5, 7.5).distanceToSqr(seen);
			// The face of the camera shows from the view area for now, so its sections wait for those of the neighbors.
			order.add(new Waiting(key, face == home ? distance + 1.0E9 : distance));
		}
		order.sort(Comparator.comparingDouble(Waiting::order));
		RenderRegionCache cache = new RenderRegionCache();
		long start = System.nanoTime();
		int room = QUEUE_LIMIT - dispatcher.getToBatchCount();
		for (Waiting waiting : order) {
			SectionRenderDispatcher.RenderSection section = SECTIONS.get(waiting.key);
			// The task of a section without all its neighbor chunks cancels itself, and nothing would mark it again.
			if (!section.hasAllNeighbors()) {
				continue;
			}
			DIRTY.remove(waiting.key);
			section.rebuildSectionAsync(dispatcher, cache);
			if (--room <= 0 || System.nanoTime() - start > BUILD_BUDGET) {
				break;
			}
		}
	}

	@SubscribeEvent
	public static void onStage(RenderLevelStageEvent event) {
		var stage = event.getStage();
		if (stage == RenderLevelStageEvent.Stage.AFTER_ENTITIES) {
			if (home >= 0 && layout != null && Minecraft.getInstance().level == level) {
				drawBodies(event);
			}
			return;
		}
		RenderType type;
		if (stage == RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS) {
			type = RenderType.solid();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_MIPPED_BLOCKS_BLOCKS) {
			type = RenderType.cutoutMipped();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS) {
			type = RenderType.cutout();
		} else if (stage == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS) {
			type = RenderType.tripwire();
		} else {
			return;
		}
		drawLayer(type, event.getCamera().getPosition(), event.getModelViewMatrix(), event.getProjectionMatrix(), event.getFrustum());
	}

	/**
	 * Draws one layer of the terrain of the other faces. The translucent layer comes from {@code LevelRendererMixin}, before
	 * vanilla draws its own: water writes depth, and that of the camera face is nearest, so it would hide theirs.
	 */
	public static void drawLayer(RenderType type, Vec3 camera, Matrix4f modelView, Matrix4f projection, Frustum frustum) {
		if (layout == null || Minecraft.getInstance().level != level || dispatcher == null) {
			return;
		}
		if (type == RenderType.solid()) {
			drawn = 0;
			place(camera);
			if (home >= 0) {
				build(camera);
			}
		}
		if (home < 0 || SECTIONS.isEmpty()) {
			return;
		}
		boolean translucent = type == RenderType.translucent();
		if (translucent) {
			sortAgain(camera);
		}
		List<Integer> faces = new ArrayList<>();
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			if (cameras[face] != null) {
				faces.add(face);
			}
		}
		// The farthest face first, for the same reason.
		faces.sort(Comparator.comparingDouble(face -> -cameras[face].distanceToSqr(layout.offsetX(face), layout.centerY + layout.radius, 0.0)));
		// Vanilla fog is a cylinder in the axes of the section, which lies on its side on a turned face. A sphere does not.
		FogShape shape = RenderSystem.getShaderFogShape();
		RenderSystem.setShaderFogShape(FogShape.SPHERE);
		for (int face : faces) {
			draw(type, camera, face, modelView, projection, frustum);
		}
		RenderSystem.setShaderFogShape(shape);
	}

	/** Sorts the water near the camera again after the camera moved, as vanilla does for its own sections. */
	private static void sortAgain(Vec3 camera) {
		if (camera.distanceToSqr(lastSort) <= 1.0) {
			return;
		}
		lastSort = camera;
		int left = SORTS_PER_FRAME;
		for (var section : SECTIONS.values()) {
			Vec3 seen = cameras[layout.regionOfX(section.getOrigin().getX())];
			if (seen != null && section.getOrigin().getCenter().add(7.5, 7.5, 7.5).closerThan(seen, SORT_REACH)
				&& section.resortTransparency(RenderType.translucent(), dispatcher) && --left <= 0) {
				return;
			}
		}
	}

	/** The entities and block entities of the neighbor faces, each drawn about the place where it shows. */
	private static void drawBodies(RenderLevelStageEvent event) {
		Minecraft minecraft = Minecraft.getInstance();
		float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
		Vec3 camera = event.getCamera().getPosition();
		PoseStack pose = event.getPoseStack();
		var buffers = minecraft.renderBuffers().bufferSource();
		var entities = minecraft.getEntityRenderDispatcher();
		Quaternionf orientation = entities.cameraOrientation();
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
			Quaternionf rotation = rotation(m);
			pose.mulPose(rotation);
			// Lit by the up of its own face, as its terrain is.
			pose.last().normal().rotate(new Quaternionf(rotation).conjugate());
			// Name tags and sprites turn to face the camera inside the turned pose, so they get the camera turned back.
			entities.overrideCameraOrientation(new Quaternionf(rotation).conjugate().mul(orientation));
			entities.render(entity, 0.0, 0.0, 0.0, Mth.lerp(partial, entity.yRotO, entity.getYRot()), partial, pose, buffers,
				entities.getPackedLightCoords(entity, partial));
			entities.overrideCameraOrientation(orientation);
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
		drawCracks(camera, pose);
	}

	/** The cracks of blocks that break on other faces. Vanilla skips them, as they are stored far away, and it ends the batch. */
	private static void drawCracks(Vec3 camera, PoseStack pose) {
		Minecraft minecraft = Minecraft.getInstance();
		for (var entry : ((LevelRendererAccessor) minecraft.levelRenderer).cubism$destructionProgress().long2ObjectEntrySet()) {
			BlockPos pos = BlockPos.of(entry.getLongKey());
			int[] m = turn(pos.getX(), pos.getZ());
			if (m == null || entry.getValue().isEmpty() || SeamInteraction.move(m, pos.getCenter()).distanceToSqr(camera) > 1024.0) {
				continue;
			}
			pushTurned(pose, pos, camera);
			var decal = new SheetedDecalTextureGenerator(
				minecraft.renderBuffers().crumblingBufferSource().getBuffer(ModelBakery.DESTROY_TYPES.get(entry.getValue().last().getProgress())), pose.last(), 1.0F);
			minecraft.getBlockRenderer().renderBreakingTexture(level.getBlockState(pos), pos, level, pose, decal, level.getModelData(pos));
			pose.popPose();
		}
	}

	/** Pushes the pose that starts at a block of another face, where it shows, or returns false for a block that is not turned. */
	public static boolean pushTurned(PoseStack pose, BlockPos pos, Vec3 camera) {
		int[] m = layout == null || home < 0 || Minecraft.getInstance().level != level ? null : turn(pos.getX(), pos.getZ());
		if (m == null) {
			return false;
		}
		Vec3 at = SeamInteraction.move(m, Vec3.atLowerCornerOf(pos)).subtract(camera);
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.mulPose(rotation(m));
		return true;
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
		Quaternionf rotation = rotation(m);
		pose.mulPose(rotation);
		pose.last().normal().rotate(new Quaternionf(rotation).conjugate());
		renderer.render(blockEntity, partial, pose, buffers, FaceLightmaps.tag(LevelRenderer.getLightColor(level, pos), pos), OverlayTexture.NO_OVERLAY);
		pose.popPose();
		drawnBodies++;
	}

	/** The motion from the face at a storage position into the face of the camera, or null if nothing there is turned. */
	private static int @Nullable [] turn(double x, double z) {
		int face = SeamInteraction.regionFace(layout, x, z);
		return face < 0 || face >= SeamLayout.FACES.length || face == home || cameras[face] == null ? null : layout.motion(face, home);
	}

	private static Quaternionf rotation(int[] m) {
		return new Quaternionf().setFromNormalized(new Matrix3f(m[0], m[3], m[6], m[1], m[4], m[7], m[2], m[5], m[8]));
	}

	/**
	 * Vanilla draws no section further than the view distance above or below the camera, so from high up the face of the
	 * camera had no ground while its neighbors had theirs. Its sections past that height show from here.
	 */
	private static boolean belowVanilla(Vec3 camera, int originY) {
		return Math.abs((Mth.floor(camera.y) & ~15) - originY) > Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
	}

	/** Whether the view area of vanilla has built the section at a position of the camera face. */
	private static boolean shownByVanilla(Vec3 camera, BlockPos origin) {
		if (belowVanilla(camera, origin.getY())) {
			return false;
		}
		var viewArea = ((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).cubism$viewArea();
		if (viewArea == null) {
			return false;
		}
		var section = ((ViewAreaInvoker) viewArea).cubism$sectionAt(origin);
		// A section past the view area shows nowhere in vanilla, and it should not show here only near an edge.
		return section == null || !section.getOrigin().equals(origin)
			|| section.getCompiled() != SectionRenderDispatcher.CompiledSection.UNCOMPILED;
	}

	private static void draw(RenderType type, Vec3 camera, int face, Matrix4f view, Matrix4f projection, Frustum frustum) {
		int[] m = layout.motion(face, home);
		Matrix4f rotation = new Matrix4f(
			m[0], m[3], m[6], 0,
			m[1], m[4], m[7], 0,
			m[2], m[5], m[8], 0,
			0, 0, 0, 1
		);
		Matrix4f modelView = new Matrix4f(view).mul(rotation);
		type.setupRenderState();
		ShaderInstance shader = RenderSystem.getShader();
		shader.setDefaultUniforms(VertexFormat.Mode.QUADS, modelView, projection, Minecraft.getInstance().getWindow());
		shader.apply();
		Uniform offset = shader.CHUNK_OFFSET;
		List<SectionRenderDispatcher.RenderSection> shown = new ArrayList<>();
		for (var entry : SECTIONS.long2ObjectEntrySet()) {
			var section = entry.getValue();
			BlockPos origin = section.getOrigin();
			if (layout.regionOfX(origin.getX()) == face && !section.getCompiled().isEmpty(type) && !UNDER_MISSING.contains(entry.getLongKey())
				&& !(face == home && shownByVanilla(camera, origin))) {
				shown.add(section);
			}
		}
		if (type == RenderType.translucent()) {
			Vec3 seen = cameras[face];
			shown.sort(Comparator.comparingDouble(section -> -section.getOrigin().getCenter().add(7.5, 7.5, 7.5).distanceToSqr(seen)));
		}
		for (var section : shown) {
			BlockPos origin = section.getOrigin();
			Vec3 moved = SeamInteraction.move(m, Vec3.atLowerCornerOf(origin));
			Vec3 far = SeamInteraction.move(m, Vec3.atLowerCornerOf(origin).add(16, 16, 16));
			if (!frustum.isVisible(new AABB(moved, far))) {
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

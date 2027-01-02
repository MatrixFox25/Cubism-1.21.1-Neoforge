package dev.cubism.client.compat.sodium.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cubism.client.compat.sodium.LevelTracker;
import dev.cubism.client.compat.sodium.SeamFaces;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SectionsAcross;
import net.caffeinemc.mods.sodium.client.SodiumClientMod;
import net.caffeinemc.mods.sodium.client.gl.device.CommandList;
import net.caffeinemc.mods.sodium.client.render.SodiumWorldRenderer;
import net.caffeinemc.mods.sodium.client.render.chunk.ChunkRenderMatrices;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTracker;
import net.caffeinemc.mods.sodium.client.render.chunk.map.ChunkTrackerHolder;
import net.caffeinemc.mods.sodium.client.render.chunk.translucent_sorting.SortBehavior;
import net.caffeinemc.mods.sodium.client.render.viewport.Viewport;
import net.caffeinemc.mods.sodium.client.services.PlatformRuntimeInformation;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives Sodium a section manager per face region, routes chunks and rebuilds to the manager of their face, and draws
 * the faces next to the camera face folded over the seams. Only applies in a world with seams.
 */
@Mixin(value = SodiumWorldRenderer.class, remap = false)
public abstract class SodiumWorldRendererMixin {
	@Shadow @Final private Minecraft client;
	@Shadow private ClientLevel level;
	@Shadow private int renderDistance;
	@Shadow private Vector3d lastCameraPos;
	@Shadow private RenderSectionManager renderSectionManager;

	@Unique private final SectionsAcross.Cache cubism$across = new SectionsAcross.Cache();
	@Unique private boolean cubism$markingAcross;
	@Unique private final Matrix4f cubism$lastView = new Matrix4f();
	@Unique private float cubism$lastFog;
	@Unique private boolean cubism$turned;

	@Shadow public abstract void reload();

	/** With Immersive Portals there are renderers of other levels too, and those draw as Sodium does without Cubism. */
	@Unique
	private boolean cubism$hasFaces() {
		return SeamFaces.activeFor(this.level);
	}

	@Inject(method = "initRenderer", at = @At("HEAD"), cancellable = true)
	private void cubism$initFaces(CommandList commands, CallbackInfo ci) {
		if (SeamFaces.activeFor(this.level)) {
			SeamFaces.destroyAllBut(this.renderSectionManager);
		}
		SeamLayout layout = this.level == null ? null : SeamLayout.of(this.level);
		if (layout == null || SeamFaces.heldByPlayer()) {
			return;
		}
		SeamFaces.leaveOthers(this.level);
		if (this.renderSectionManager != null) {
			this.renderSectionManager.destroy();
		}
		SortBehavior sort = PlatformRuntimeInformation.getInstance().isDevelopmentEnvironment() && !SodiumClientMod.options().debug.terrainSortingEnabled
			? SortBehavior.OFF : SortBehavior.DYNAMIC_DEFER_NEARBY_ZERO_FRAMES;
		this.renderDistance = this.client.options.getEffectiveRenderDistance();
		int face = SeamFaces.faceOfCamera(layout, this.client.gameRenderer.getMainCamera());
		SeamFaces.start(this.level, layout, this.renderDistance, sort, face);
		this.renderSectionManager = SeamFaces.manager(face);
		ChunkTracker.forEachChunk(ChunkTrackerHolder.get(this.level).getReadyChunks(), (x, z) -> SeamFaces.manager(SeamFaces.faceOfChunk(x)).onChunkAdded(x, z));
		ci.cancel();
	}

	/** Before the first chunk of the level comes. */
	@Inject(method = "loadLevel", at = @At("HEAD"))
	private void cubism$tellTracker(ClientLevel level, CallbackInfo ci) {
		((LevelTracker) ChunkTrackerHolder.get(level)).cubism$setLevel(level);
	}

	@Inject(method = "unloadLevel", at = @At("HEAD"))
	private void cubism$deleteFaces(CallbackInfo ci) {
		if (this.cubism$hasFaces()) {
			SeamFaces.destroyAllBut(this.renderSectionManager);
		}
	}

	@Inject(method = "processChunkEvents", at = @At("HEAD"), cancellable = true)
	private void cubism$routeChunkEvents(CallbackInfo ci) {
		if (!this.cubism$hasFaces()) {
			return;
		}
		SeamFaces.forEachManager(RenderSectionManager::beforeSectionUpdates);
		ChunkTrackerHolder.get(this.level).forEachEvent(
			(x, z) -> SeamFaces.manager(SeamFaces.faceOfChunk(x)).onChunkAdded(x, z),
			(x, z) -> {
				RenderSectionManager manager = SeamFaces.existing(SeamFaces.faceOfChunk(x));
				if (manager != null) {
					manager.onChunkRemoved(x, z);
				}
			});
		ci.cancel();
	}

	@Inject(method = "setupTerrain", at = @At("HEAD"))
	private void cubism$swapPrimary(Camera camera, Viewport viewport, boolean spectator, boolean immediately, CallbackInfo ci) {
		// The layout of the cube comes after the level, and goes with it.
		if (SeamFaces.outdated(this.level)) {
			this.reload();
		}
		if (!this.cubism$hasFaces()) {
			return;
		}
		int face = SeamFaces.faceOfCamera(SeamLayout.of(this.level), camera);
		if (face != SeamFaces.primary()) {
			this.lastCameraPos = SeamFaces.setPrimary(face, this.lastCameraPos);
			this.renderSectionManager = SeamFaces.manager(face);
			this.renderSectionManager.markGraphDirty();
		}
		SeamFaces.aim(camera);
		// Sodium compares the yaw and the pitch. The camera of the cube also turns with the pull near an edge.
		Matrix4f view = new Matrix4f(RenderSystem.getProjectionMatrix()).rotate(camera.rotation().conjugate(new Quaternionf()));
		float fog = RenderSystem.getShaderFogEnd();
		this.cubism$turned = !view.equals(this.cubism$lastView, 1.0E-4F) || fog != this.cubism$lastFog;
		if (this.cubism$turned) {
			this.cubism$lastView.set(view);
			this.cubism$lastFog = fog;
			this.renderSectionManager.markGraphDirty();
		}
	}

	@Inject(method = "setupTerrain", at = @At("TAIL"))
	private void cubism$driveFaces(Camera camera, Viewport viewport, boolean spectator, boolean immediately, CallbackInfo ci) {
		if (this.cubism$hasFaces()) {
			SeamFaces.drive(camera, viewport, spectator, immediately, this.cubism$turned, immediately ? this.renderDistance : 1);
		}
	}

	/** The other faces draw their water before the camera face, which is nearest, so that its water does not hide theirs. */
	@Inject(method = "drawChunkLayer", at = @At("HEAD"))
	private void cubism$drawFacesWater(RenderType layer, ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
		if (this.cubism$hasFaces() && layer == RenderType.translucent()) {
			SeamFaces.draw(layer, matrices);
		}
	}

	@Inject(method = "drawChunkLayer", at = @At("TAIL"))
	private void cubism$drawFaces(RenderType layer, ChunkRenderMatrices matrices, double x, double y, double z, CallbackInfo ci) {
		if (this.cubism$hasFaces() && layer == RenderType.solid()) {
			SeamFaces.draw(layer, matrices);
		}
	}

	@Inject(method = "scheduleTerrainUpdate", at = @At("TAIL"))
	private void cubism$dirtyFaces(CallbackInfo ci) {
		if (this.cubism$hasFaces()) {
			SeamFaces.forEachManager(RenderSectionManager::markGraphDirty);
		}
	}

	/** The sections across the seam mesh against the blocks and the light of this one, so they are built again with it. */
	@Inject(method = "scheduleRebuildForChunk", at = @At("HEAD"), cancellable = true)
	private void cubism$routeRebuild(int x, int y, int z, boolean important, CallbackInfo ci) {
		if (!this.cubism$hasFaces()) {
			return;
		}
		RenderSectionManager manager = SeamFaces.existing(SeamFaces.faceOfChunk(x));
		if (manager != null) {
			manager.scheduleRebuild(x, y, z, important);
		}
		// The layout goes before the managers when the player leaves the cube, and the next frame builds everything again.
		SeamLayout layout = SeamLayout.of(this.level);
		// The guard stops the marks from bouncing back across the seam.
		if (layout != null && !this.cubism$markingAcross) {
			this.cubism$markingAcross = true;
			try {
				this.cubism$across.forEach(layout, x, y, z, (ax, ay, az) -> ((SodiumWorldRenderer) (Object) this).scheduleRebuildForChunk(ax, ay, az, important));
			} finally {
				this.cubism$markingAcross = false;
			}
		}
		ci.cancel();
	}

	@Inject(method = "isSectionReady", at = @At("HEAD"), cancellable = true)
	private void cubism$routeReady(int x, int y, int z, CallbackInfoReturnable<Boolean> cir) {
		if (this.cubism$hasFaces()) {
			RenderSectionManager manager = SeamFaces.existing(SeamFaces.faceOfChunk(x));
			cir.setReturnValue(manager != null && manager.isSectionBuilt(x, y, z));
		}
	}
}

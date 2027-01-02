package dev.cubism.neoforge.clientmixin;

import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.TurnedFaces;
import dev.cubism.seam.SectionsAcross;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	/** The cosine of half the angle that the camera may turn before vanilla looks for the sections in view again, about one degree. */
	@Unique private static final float SAME_VIEW = 0.99996F;

	@Shadow private @Nullable ViewArea viewArea;
	@Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
	@Shadow private double prevCamRotX;
	@Shadow private int lastCameraSectionX;
	/** Each level that shows has a renderer, with a mod for portals. */
	@Shadow private @Nullable ClientLevel level;

	@Unique private final Quaternionf cubism$culledFor = new Quaternionf();

	@Unique private boolean cubism$markingAcross;
	@Unique private final SectionsAcross.Cache cubism$across = new SectionsAcross.Cache();

	@Shadow
	private void setSectionDirty(int sectionX, int sectionY, int sectionZ, boolean reRenderOnMainThread) {
	}

	/**
	 * Block and light changes mark sections of the view area only. The turned faces hear of them here, and so do the
	 * sections across the seam, which are built against the blocks and the light of this one.
	 */
	@Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"), cancellable = true)
	private void cubism$dirtyTurned(int x, int y, int z, boolean onMainThread, CallbackInfo ci) {
		// Sodium takes this method over and has no view area. SodiumWorldRendererMixin marks the sections there.
		if (SeamClient.SODIUM) {
			return;
		}
		TurnedFaces.setDirty(x, y, z);
		SeamLayout layout = this.level == null ? null : SeamLayout.of(this.level);
		if (layout == null) {
			return;
		}
		// The guard stops the marks from bouncing back across the seam.
		if (!this.cubism$markingAcross) {
			this.cubism$markingAcross = true;
			try {
				this.cubism$across.forEach(layout, x, y, z, (ax, ay, az) -> this.setSectionDirty(ax, ay, az, onMainThread));
			} finally {
				this.cubism$markingAcross = false;
			}
		}
		// Before the first frame the view area of Immersive Portals is empty, and it logs an error for each question.
		if (this.lastCameraSectionX == Integer.MIN_VALUE) {
			return;
		}
		// The view area takes any position modulo its size, so each change on another face built a section of this one again.
		var section = this.viewArea == null ? null : ((ViewAreaInvoker) this.viewArea).cubism$sectionAt(SectionPos.of(x, y, z).origin());
		BlockPos origin = section == null ? null : section.getOrigin();
		if (origin == null || origin.getX() != x << 4 || origin.getY() != y << 4 || origin.getZ() != z << 4) {
			ci.cancel();
		}
	}

	/**
	 * Vanilla looks for the sections in view again only when the yaw or the pitch of the camera changes. The camera of the
	 * cube also turns with the pull near an edge, and the sections that came into view that way stayed away.
	 */
	@Inject(method = "setupRender", at = @At("HEAD"))
	private void cubism$lookAgain(Camera camera, Frustum frustum, boolean captured, boolean spectator, CallbackInfo ci) {
		if (Math.abs(this.cubism$culledFor.dot(camera.rotation())) < SAME_VIEW) {
			this.cubism$culledFor.set(camera.rotation());
			this.prevCamRotX = Double.NaN;
		}
	}

	@Inject(method = "compileSections", at = @At("HEAD"))
	private void cubism$hideOtherFaces(Camera camera, CallbackInfo ci) {
		TurnedFaces.hideOtherFaces(this.visibleSections, camera.getPosition());
	}

	/** The other faces draw their water before the camera face, which is nearest, so that its water does not hide theirs. */
	@Inject(method = "renderSectionLayer", at = @At("HEAD"))
	private void cubism$waterOfOtherFaces(RenderType type, double x, double y, double z, Matrix4f modelView, Matrix4f projection, CallbackInfo ci) {
		if (type == RenderType.translucent()) {
			TurnedFaces.drawTranslucent(modelView, projection);
		}
	}
}

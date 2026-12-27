package dev.cubism.neoforge.clientmixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.cubism.neoforge.client.TurnedFaces;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block and light changes mark sections of the view area only. The turned faces hear of them here. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Shadow @Final private ObjectArrayList<SectionRenderDispatcher.RenderSection> visibleSections;
	@Shadow private double prevCamRotX;

	/** The cosine of half the angle that the camera may turn before that, about one degree. */
	@Unique private static final float SAME_VIEW = 0.99996F;
	@Unique private final Quaternionf cubism$culledFor = new Quaternionf();

	@Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"))
	private void cubism$dirtyTurned(int x, int y, int z, boolean onMainThread, CallbackInfo ci) {
		TurnedFaces.setDirty(x, y, z);
	}

	/** A targeted block across a seam is stored in another face region. Its outline goes where the block shows. */
	@WrapMethod(method = "renderHitOutline")
	private void cubism$outlineAcrossSeam(
		PoseStack pose, VertexConsumer lines, Entity entity, double x, double y, double z, BlockPos pos, BlockState state, Operation<Void> original
	) {
		if (!TurnedFaces.pushTurned(pose, pos, new Vec3(x, y, z))) {
			original.call(pose, lines, entity, x, y, z, pos, state);
			return;
		}
		original.call(pose, lines, entity, (double) pos.getX(), (double) pos.getY(), (double) pos.getZ(), pos, state);
		pose.popPose();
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

	@Inject(method = "renderSectionLayer", at = @At("HEAD"))
	private void cubism$waterBelow(RenderType type, double x, double y, double z, Matrix4f view, Matrix4f projection, CallbackInfo ci) {
		if (type == RenderType.translucent()) {
			TurnedFaces.drawLayer(type, new Vec3(x, y, z), view, projection, ((LevelRenderer) (Object) this).getFrustum());
		}
	}
}

package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The model of the local player stands upright in the view frame of {@link CubeFlight}, as the camera does. This version
 * poses the model from the angles of the player itself, so they are the angles in the frame while it draws.
 */
@Mixin(PlayerRenderer.class)
public abstract class AvatarRendererMixin {
	/** The turn into the frame of the player that draws now. Render thread only. */
	@Unique
	private @Nullable Quaternionf cubism$toAir;

	@WrapMethod(method = "render(Lnet/minecraft/client/player/AbstractClientPlayer;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V")
	private void cubism$poseInAirFrame(AbstractClientPlayer entity, float yaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, Operation<Void> original) {
		Quaternionf air = entity instanceof LocalPlayer && SeamClient.drawsLevel ? CubeFlight.viewFrame(entity, partialTicks) : null;
		if (air == null || CubeFlight.isIdentity(air)) {
			original.call(entity, yaw, partialTicks, poseStack, buffers, light);
			return;
		}
		LocalPlayer player = (LocalPlayer) entity;
		// In space the body floats, and its box stays upright in the cube frame while the view frame turns with the
		// planet, so it turns about its center, as in flight, or the feet would swing off the box.
		SeamLayout layout = SeamLayout.of(player.level());
		// In a level without a cube only open space has such a frame.
		boolean floating = layout == null || SeamInteraction.regionFace(layout, player.getX(), player.getZ()) == SeamLayout.SPACE;
		float flight = floating ? 1.0F : CubeFlight.flightWeight(partialTicks);

		float yRot = player.getYRot();
		float yRotO = player.yRotO;
		float xRot = player.getXRot();
		float xRotO = player.xRotO;
		float headYaw = player.yHeadRot;
		float headYawO = player.yHeadRotO;
		float bodyYaw = player.yBodyRot;
		float bodyYawO = player.yBodyRotO;
		// The look of this frame. The head yaw follows it a tick late, and close to straight down in a tilted frame the
		// yaw turns far for a small turn of the look, so the late yaw with the pitch of this frame jerked the model.
		float[] head = CubeFlight.anglesIn(air, player.getViewYRot(partialTicks), player.getViewXRot(partialTicks));
		// The body keeps its yaw relative to the head. Its own direction turned into the air frame would point off the
		// look. In a glide the bank already shows the flight, so the body follows the head there.
		float body = player.isFallFlying() ? head[0]
			: head[0] + Mth.wrapDegrees(Mth.rotLerp(partialTicks, bodyYawO, bodyYaw) - Mth.rotLerp(partialTicks, headYawO, headYaw));
		Vec3 seat = CubeFlight.seatShift(player, partialTicks);
		poseStack.pushPose();
		if (seat != null) {
			poseStack.translate(seat.x, seat.y, seat.z);
		}
		// In flight the body turns about its center. On the ground it turns about the feet, which stand on the surface.
		poseStack.rotateAround(air, 0.0F, player.getBbHeight() / 2.0F * flight, 0.0F);
		player.setYRot(head[0]);
		player.yRotO = head[0];
		player.setXRot(head[1]);
		player.xRotO = head[1];
		player.yHeadRot = head[0];
		player.yHeadRotO = head[0];
		player.yBodyRot = body;
		player.yBodyRotO = body;
		this.cubism$toAir = new Quaternionf(air).conjugate();
		try {
			original.call(entity, head[0], partialTicks, poseStack, buffers, light);
		} finally {
			this.cubism$toAir = null;
			player.setYRot(yRot);
			player.yRotO = yRotO;
			player.setXRot(xRot);
			player.xRotO = xRotO;
			player.yHeadRot = headYaw;
			player.yHeadRotO = headYawO;
			player.yBodyRot = bodyYaw;
			player.yBodyRotO = bodyYawO;
			poseStack.popPose();
		}
	}

	/** The bank of the glide compares the flight with the look across the horizontal of the air frame. */
	@WrapOperation(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/AbstractClientPlayer;getDeltaMovementLerped(F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$bankInAirFrame(AbstractClientPlayer player, float partialTicks, Operation<Vec3> original) {
		Vec3 movement = original.call(player, partialTicks);
		if (this.cubism$toAir == null) {
			return movement;
		}
		Vector3f turned = this.cubism$toAir.transform(new Vector3f((float) movement.x, (float) movement.y, (float) movement.z));
		return new Vec3(turned.x, turned.y, turned.z);
	}
}

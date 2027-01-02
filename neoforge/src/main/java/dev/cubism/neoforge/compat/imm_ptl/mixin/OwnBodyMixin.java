package dev.cubism.neoforge.compat.imm_ptl.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.IrisLink;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import qouteall.imm_ptl.core.render.context_management.WorldRenderInfo;

/**
 * Immersive Portals draws the body of the player in the view through a portal, and leaves it out when the camera is close to
 * the eye. It goes by the eye of vanilla, over the feet. On the side of a cube the camera is a bit more than a block from there,
 * and for a frame or two at each crossing the screen showed the inside of the own head.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class OwnBodyMixin {
	/** From the eye, in blocks. The corner of the head is 0.43 away from its middle. */
	@Unique private static final double IN_HEAD = 0.6;

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void cubism$notFromInside(Entity entity, double x, double y, double z, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
		if (!(entity instanceof LocalPlayer) || !WorldRenderInfo.isRendering() || !Minecraft.getInstance().options.getCameraType().isFirstPerson()
			|| SeamClient.IRIS && IrisLink.shadowsActive()) {
			return;
		}
		// The place is relative to the camera, which can be in another level. The eye is at the same place of the body there.
		Vec3 eye = CubeFlight.eyePosition(entity, partialTicks, entity.getEyePosition(partialTicks)).subtract(entity.getPosition(partialTicks));
		if (eye.add(x, y, z).lengthSqr() < IN_HEAD * IN_HEAD) {
			ci.cancel();
		}
	}
}

package dev.cubism.neoforge.client;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityLock;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The player crosses an edge on its own client, and the server follows with the first movement in the new region. The
 * turned look keeps the view direction. What is left of the jump is a roll of the view, which eases away.
 */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCrossing {
	/** The part of the roll that is left after a tick. */
	private static final float EASE = 0.75F;

	private static float roll;
	private static float rollO;

	private ClientCrossing() {
	}

	@SubscribeEvent
	public static void onPlayerTick(PlayerTickEvent.Post event) {
		if (!(event.getEntity() instanceof LocalPlayer player)) {
			return;
		}
		rollO = roll;
		roll = Math.abs(roll) < 0.1F ? 0.0F : roll * EASE;
		SeamLayout layout = SeamLayout.of(player.level());
		if (layout == null || player.isPassenger()) {
			return;
		}
		Vec3 center = player.getBoundingBox().getCenter();
		int region = SeamInteraction.regionFace(layout, center.x, center.z);
		int target = SeamCrossing.spaceTarget(layout, player, region, 0.0);
		if (target < 0) {
			if (region == SeamLayout.SPACE || GravityLock.locked(player)) {
				return;
			}
			boolean spectator = player.isSpectator();
			int face = layout.crossingFace(center.x, center.y, center.z, spectator ? 4.0 : SeamCrossing.MARGIN);
			if (face < 0) {
				return;
			}
			target = layout.crossingTarget(region, face, center.x, center.y, center.z);
			SeamCrossing.Turned turned = SeamCrossing.turned(layout, player, target);
			// Without the ground, a jump over the diagonal would cross, fall in the new gravity and cross back.
			if (!spectator && !SeamCrossing.flies(player) && target != SeamLayout.SPACE
				&& layout.crossingFace(center.x, center.y, center.z, SeamCrossing.FORCED_MARGIN) < 0
				&& !SeamCrossing.landsOn(player.level(), player, turned.position())) {
				return;
			}
		}
		cross(layout, player, region, target);
	}

	private static void cross(SeamLayout layout, LocalPlayer player, int from, int to) {
		SeamCrossing.Turned turned = SeamCrossing.turned(layout, player, to);
		Quaternionf before = view(player.getYRot(), player.getXRot(), roll);
		int[] m = layout.motion(from, to);
		Vector3f upBefore = before.transform(new Vector3f(0.0F, 1.0F, 0.0F));
		Vec3 up = SeamInteraction.rotate(m, new Vec3(upBefore.x, upBefore.y, upBefore.z));
		Vector3f local = view(turned.yRot(), turned.xRot(), 0.0F).conjugate().transform(up.toVector3f());
		roll = (float) Math.toDegrees(Math.atan2(local.x, local.y));
		rollO = roll;

		float headOffset = player.getYHeadRot() - player.getYRot();
		player.moveTo(turned.position().x, turned.position().y, turned.position().z, turned.yRot(), turned.xRot());
		player.setOldPosAndRot();
		player.setDeltaMovement(turned.velocity());
		player.setYHeadRot(turned.yRot() + headOffset);
		player.yHeadRotO = player.getYHeadRot();
		player.yBodyRot = turned.yRot();
		player.yBodyRotO = turned.yRot();
		player.yBob = player.yBobO = turned.yRot();
		player.xBob = player.xBobO = turned.xRot();
	}

	/** The rotation of the camera, as {@code Camera.setRotation} builds it. */
	private static Quaternionf view(float yRot, float xRot, float roll) {
		float radians = (float) (Math.PI / 180.0);
		return new Quaternionf().rotationYXZ((float) Math.PI - yRot * radians, -xRot * radians, -roll * radians);
	}

	@SubscribeEvent
	public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
		if (roll != 0.0F || rollO != 0.0F) {
			event.setRoll(event.getRoll() + net.minecraft.util.Mth.rotLerp((float) event.getPartialTick(), rollO, roll));
		}
	}
}

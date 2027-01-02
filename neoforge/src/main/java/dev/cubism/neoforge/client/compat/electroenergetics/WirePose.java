package dev.cubism.neoforge.client.compat.electroenergetics;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.SeamClient;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The pose of the wire that is drawn. The stored place of a wire of another face is not where it shows. */
public final class WirePose {
	private static boolean entered;
	/** From the face of the wire to that of the camera, or null on one face. */
	private static int @Nullable [] motion;
	/** The camera as the face of the wire has it. */
	private static Vec3 camera = Vec3.ZERO;

	private WirePose() {}

	public static boolean onCube() {
		return AcrossEdges.layout(Minecraft.getInstance().level) != null;
	}

	/** Turns a pose with its origin at the zero of the world to the face of {@code place}. */
	public static void enter(PoseStack pose, @Nullable Vec3 place) {
		leave(pose);
		Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		motion = place == null ? null : AcrossEdges.motion(Minecraft.getInstance().level, place, eye);
		if (motion == null) {
			return;
		}
		camera = AcrossEdges.shown(Minecraft.getInstance().level, eye, place);
		entered = true;
		pose.pushPose();
		// The way from the camera is short, and the floats of the pose keep it exact far from the zero of the world.
		pose.translate(eye.x, eye.y, eye.z);
		pose.mulPose(SeamClient.motionRotation(motion));
		pose.translate(-camera.x, -camera.y, -camera.z);
	}

	public static void leave(PoseStack pose) {
		if (entered) {
			pose.popPose();
		}
		entered = false;
		motion = null;
	}

	/** Where a place on the face of the wire shows. */
	public static Vec3 seen(Vec3 pos) {
		return motion == null ? pos : SeamInteraction.move(motion, pos);
	}

	/** The camera in the frame of the wire, when {@code place} is the camera. */
	public static Vec3 camera(Vec3 place) {
		return motion != null && place.equals(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) ? camera : place;
	}
}

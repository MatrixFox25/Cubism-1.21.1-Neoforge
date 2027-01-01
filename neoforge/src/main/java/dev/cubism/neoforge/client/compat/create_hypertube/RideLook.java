package dev.cubism.neoforge.client.compat.create_hypertube;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The mod eases the look and the camera of a rider by angles of its own. They turn with the player over an edge. */
public final class RideLook {
	private int face = -1;

	/** The motion over the edge that the player crossed since the last call, or null. */
	public int @Nullable [] crossed() {
		LocalPlayer player = Minecraft.getInstance().player;
		SeamLayout layout = player == null ? null : AcrossEdges.layout(player.level());
		int now = layout == null ? -1 : SeamInteraction.regionFace(layout, player.getX(), player.getZ());
		int before = this.face;
		this.face = now;
		return before < 0 || now < 0 || before == now ? null : layout.motion(before, now);
	}

	/** The yaw and the pitch of a look on the next face. */
	public static float[] turn(int[] m, float yaw, float pitch) {
		Vec3 look = SeamInteraction.rotate(m, Vec3.directionFromRotation(pitch, yaw));
		return new float[] {(float) Math.toDegrees(Math.atan2(-look.x, look.z)), (float) Math.toDegrees(Math.asin(Mth.clamp(-look.y, -1.0, 1.0)))};
	}
}

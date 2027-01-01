package dev.cubism.neoforge.client.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.SeamClient;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Draws what belongs to a block of another face than the one that is drawn. */
public final class EdgePose {
	private EdgePose() {}

	/** Moves a pose with its origin at {@code origin} to the corner of the block {@code there}, turned as the face of that. False on one face. */
	public static boolean to(PoseStack pose, BlockGetter level, Vec3 origin, BlockPos there) {
		int[] m = AcrossEdges.motion(level, there, BlockPos.containing(origin));
		if (m == null) {
			return false;
		}
		Vec3 corner = SeamInteraction.move(m, Vec3.atLowerCornerOf(there)).subtract(origin);
		pose.translate(corner.x, corner.y, corner.z);
		pose.mulPose(SeamClient.motionRotation(m));
		return true;
	}

	/** Where a place shows to the player. */
	public static Vec3 seen(Vec3 pos) {
		Minecraft minecraft = Minecraft.getInstance();
		return CubeTracks.shown(AcrossEdges.layout(minecraft.level), pos, minecraft.player.position());
	}

	public static AABB seen(AABB box) {
		return new AABB(seen(box.getMinPosition()), seen(box.getMaxPosition()));
	}
}

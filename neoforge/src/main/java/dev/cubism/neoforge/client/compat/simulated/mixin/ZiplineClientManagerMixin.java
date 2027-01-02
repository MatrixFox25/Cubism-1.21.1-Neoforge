package dev.cubism.neoforge.client.compat.simulated.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ZiplineClientManager.class, remap = false)
public abstract class ZiplineClientManagerMixin {
	/** The player points at a rope and hangs on it where it shows on the face of the player, also when it starts on another one. */
	@ModifyExpressionValue(
		method = {
			"raycastRope", "ridingTick",
			"getClosestPointOnStrand(Ldev/simulated_team/simulated/content/blocks/rope/strand/client/ClientRopeStrand;Lnet/minecraft/world/phys/Vec3;)Ldev/simulated_team/simulated/content/blocks/rope/strand/client/ZiplineClientManager$ClosestQuery;"
		},
		at = @At(value = "INVOKE", target = "Ldev/simulated_team/simulated/content/blocks/rope/strand/client/ClientRopePoint;position()Lorg/joml/Vector3d;")
	)
	private static Vector3d cubism$onFaceOfPlayer(Vector3d point) {
		Minecraft minecraft = Minecraft.getInstance();
		int[] m = AcrossEdges.motion(minecraft.level, new Vec3(point.x, point.y, point.z), minecraft.player.position());
		return m == null ? point : JOMLConversion.toJOML(SeamInteraction.move(m, new Vec3(point.x, point.y, point.z)));
	}
}

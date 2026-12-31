package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.contraptions.actors.seat.ContraptionPlayerPassengerRotation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Create turns the look of a rider with the train. */
@Mixin(ContraptionPlayerPassengerRotation.class)
public abstract class PassengerRotationMixin {
	/** A carriage closer to an edge than this can lean over it. */
	@Unique
	private static final double CUBISM$EDGE = 16.0;

	@Unique
	private static int cubism$lastFace = -1;

	/** The crossing turned the look already, and the angles of the carriage before it belong to another frame. */
	@WrapOperation(method = "frame", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/createmod/catnip/math/AngleHelper;getShortestAngleDiff(DD)F"))
	private static float cubism$yawOnOneFace(double yaw, double last, Operation<Float> original) {
		LocalPlayer player = Minecraft.getInstance().player;
		SeamLayout layout = AcrossEdges.layout(player.level());
		int face = layout == null ? -1 : CubeTracks.face(layout, player.getVehicle().position());
		boolean crossed = face != cubism$lastFace;
		cubism$lastFace = face;
		return crossed ? 0.0F : original.call(yaw, last);
	}

	/** Over an edge the view turns with the ground (see CubeFlight). With the pitch of the carriage on top it turned twice as far. */
	@WrapOperation(method = "frame", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/createmod/catnip/math/AngleHelper;getShortestAngleDiff(DD)F"))
	private static float cubism$pitchAwayFromEdges(double pitch, double last, Operation<Float> original) {
		LocalPlayer player = Minecraft.getInstance().player;
		SeamLayout layout = AcrossEdges.layout(player.level());
		Vec3 pos = player.getVehicle().position();
		int face = layout == null ? -1 : CubeTracks.face(layout, pos);
		return face >= 0 && face != SeamLayout.SPACE && layout.pastWedge(face, pos.x, pos.y, pos.z) > -CUBISM$EDGE ? 0.0F : original.call(pitch, last);
	}
}

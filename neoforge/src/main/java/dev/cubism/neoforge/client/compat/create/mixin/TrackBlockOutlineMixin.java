package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockOutline;
import dev.cubism.client.CubeFlight;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrackBlockOutline.class)
public abstract class TrackBlockOutlineMixin {
	/** A curve over an edge is stored with its first end. From the face of the other end the player points at it too. */
	@WrapOperation(method = "pickCurves", at = @At(value = "INVOKE", ordinal = 1, target = "Ljava/util/Map;values()Ljava/util/Collection;"))
	private static Collection<BezierConnection> cubism$curvesWhereSeen(Map<?, BezierConnection> curves, Operation<Collection<BezierConnection>> original) {
		Collection<BezierConnection> all = original.call(curves);
		Minecraft minecraft = Minecraft.getInstance();
		SeamLayout layout = AcrossEdges.layout(minecraft.level);
		if (layout == null || all.stream().allMatch(curve -> EdgeCurve.motion(curve) == null)) {
			return all;
		}
		Vec3 eye = minecraft.player.getEyePosition();
		List<BezierConnection> seen = new ArrayList<>();
		for (BezierConnection curve : all) {
			boolean away = EdgeCurve.motion(curve) != null && CubeTracks.face(layout, eye) != CubeTracks.face(layout, curve.starts.getFirst());
			seen.add(away ? EdgeCurve.shown(layout, curve, eye) : curve);
		}
		return seen;
	}

	/** The view leans over an edge, and the eye with it. The curve must be the one that the crosshair is on. */
	@WrapOperation(method = "pickCurves", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getEyePosition(F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$pointFromShownEye(LocalPlayer player, float partialTicks, Operation<Vec3> original) {
		return CubeFlight.eyePosition(player, partialTicks, original.call(player, partialTicks));
	}
}

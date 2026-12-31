package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.SeamInteraction;
import net.createmod.catnip.data.Couple;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The pieces of rail along a curve. */
@Mixin(targets = "com.simibubi.create.content.trains.track.BezierConnection$Bezierator")
public abstract class BezieratorMixin {
	/** How high Create lays the rails over the line of the track. */
	private static final double CUBISM$RAILS = 3.0 / 16.0;

	@Shadow
	@Final
	private Vec3 faceNormal1;

	@Shadow
	@Final
	private Vec3 faceNormal2;

	@WrapOperation(method = "<init>", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;starts:Lnet/createmod/catnip/data/Couple;"))
	private Couple<Vec3> cubism$startsInOneFrame(BezierConnection curve, Operation<Couple<Vec3>> original) {
		Couple<Vec3> starts = original.call(curve);
		int[] back = EdgeCurve.inverse(EdgeCurve.motion(curve));
		return back == null ? starts : Couple.create(starts.getFirst(), SeamInteraction.move(back, starts.getSecond()));
	}

	@WrapOperation(method = "<init>", at = {
		@At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;axes:Lnet/createmod/catnip/data/Couple;"),
		@At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;normals:Lnet/createmod/catnip/data/Couple;")
	})
	private Couple<Vec3> cubism$waysInOneFrame(BezierConnection curve, Operation<Couple<Vec3>> original) {
		Couple<Vec3> ways = original.call(curve);
		int[] back = EdgeCurve.inverse(EdgeCurve.motion(curve));
		return back == null ? ways : Couple.create(ways.getFirst(), SeamInteraction.rotate(back, ways.getSecond()));
	}

	/** The iterator lifts all rails along the up of the first end. On a curve over an edge the up turns. */
	@ModifyReturnValue(method = "next()Lcom/simibubi/create/content/trains/track/BezierConnection$Segment;", at = @At("RETURN"))
	private BezierConnection.Segment cubism$liftAlongUp(BezierConnection.Segment segment) {
		if (EdgeCurve.bends(this.faceNormal1, this.faceNormal2)) {
			segment.position = segment.position.add(segment.derivative.cross(segment.normal).subtract(EdgeCurve.UP).scale(CUBISM$RAILS));
		}
		return segment;
	}
}

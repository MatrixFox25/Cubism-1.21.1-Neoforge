package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.SeamInteraction;
import java.util.Collection;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Create gives the link between two dimensions no length and no place between its ends, and so is a link over an edge. */
@Mixin(TrackEdge.class)
public abstract class TrackEdgeMixin {
	@Shadow
	public TrackNode node1;

	@Shadow
	public TrackNode node2;

	@Shadow
	BezierConnection turn;

	@Unique
	private SeamLayout cubism$layout() {
		return SeamLayout.ofAnyLevel(this.node1.getLocation().dimension);
	}

	/** A direction at the point {@code t} of a curve over an edge, in the frame of the face there. */
	@Unique
	private Vec3 cubism$way(double from, double to, double t) {
		Vec3 way = this.turn.getPosition(to).subtract(this.turn.getPosition(from)).normalize();
		return EdgeCurve.pastEdge(this.cubism$layout(), this.turn.getPosition(t)) ? SeamInteraction.rotate(EdgeCurve.motion(this.turn), way) : way;
	}

	@ModifyReturnValue(method = "isInterDimensional", at = @At("RETURN"))
	private boolean cubism$overEdge(boolean interDimensional) {
		return interDimensional || this.turn == null && CubeTracks.meetAtEdge(this.node1.getLocation(), this.node2.getLocation());
	}

	/** The clients look for the way a train took by the directions of the tracks, so the link goes on as the tracks at its ends do. */
	@WrapMethod(method = "getDirection")
	private Vec3 cubism$directionOverEdge(boolean fromFirst, Operation<Vec3> original) {
		if (EdgeCurve.motion(this.turn) != null) {
			return fromFirst ? this.cubism$way(0.0, 0.25, 0.0) : this.cubism$way(0.75, 1.0, 1.0);
		}
		if (this.turn != null || !CubeTracks.meetAtEdge(this.node1.getLocation(), this.node2.getLocation())) {
			return original.call(fromFirst);
		}
		return fromFirst ? CubeTracks.wayOver(this.node1.getLocation(), false) : CubeTracks.wayOver(this.node2.getLocation(), true);
	}

	@WrapMethod(method = "getDirectionAt")
	private Vec3 cubism$directionOnCurve(double distance, Operation<Vec3> original) {
		if (EdgeCurve.motion(this.turn) == null) {
			return original.call(distance);
		}
		double length = this.turn.getLength();
		double t = Mth.clamp(distance / length, 0.0, 1.0);
		return this.cubism$way(Math.max(0.0, t - 0.5 / length), Math.min(1.0, t + 0.5 / length), t);
	}

	/** A train is stored on the face it stands on, and so are the points of a curve over an edge. */
	@ModifyReturnValue(method = "getPosition", at = @At(value = "RETURN", ordinal = 0))
	private Vec3 cubism$placeOnCurve(Vec3 pos) {
		int[] m = EdgeCurve.motion(this.turn);
		return m == null ? pos : EdgeCurve.stored(this.cubism$layout(), m, pos);
	}

	@WrapMethod(method = "getNormal")
	private Vec3 cubism$upOnCurve(@Nullable TrackGraph graph, double t, Operation<Vec3> original) {
		Vec3 up = original.call(graph, t);
		int[] m = EdgeCurve.motion(this.turn);
		return m != null && EdgeCurve.pastEdge(this.cubism$layout(), this.turn.getPosition(Mth.clamp(t, 0.0, 1.0))) ? SeamInteraction.rotate(m, up) : up;
	}

	/** Create looks for crossings from above, on tracks of one height. The heights of two faces can be the same number. */
	@WrapMethod(method = "getIntersection")
	private Collection<double[]> cubism$noCrossingOverEdge(TrackNode node1, TrackNode node2, TrackEdge other, TrackNode other1, TrackNode other2, Operation<Collection<double[]>> original) {
		return EdgeCurve.motion(this.turn) != null || EdgeCurve.motion(other.getTurn()) != null ? List.of() : original.call(node1, node2, other, other1, other2);
	}
}

package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackPlacement.ConnectingFrom;
import com.simibubi.create.content.trains.track.TrackShape;
import com.simibubi.create.infrastructure.config.AllConfigs;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A curved track that bends over an edge, from a level track of one face to a level track of the next. All that Create looks
 * up in the level or in its graph of the tracks stays as it is stored: each end has its position, its way and its up in the
 * frame of its own face. Only the shape between them needs one frame, that of the first end, and the motion into it.
 * {@link BezierConnection} implements this.
 */
public interface EdgeCurve {
	/** The motion from the face of the first end to that of the second, or null for a curve on one face. */
	int @Nullable [] cubism$motion();

	void cubism$motion(int @Nullable [] motion);

	Vec3 UP = new Vec3(0.0, 1.0, 0.0);

	/** Create has no curve with ends a quarter turn apart in their up, on one face there is no such place. */
	static boolean bends(Vec3 up1, Vec3 up2) {
		return Math.abs(up1.dot(up2)) < 1.0E-3;
	}

	static int @Nullable [] motion(@Nullable BezierConnection curve) {
		return curve == null ? null : ((EdgeCurve) curve).cubism$motion();
	}

	static int @Nullable [] inverse(int @Nullable [] m) {
		if (m == null) {
			return null;
		}
		int[] back = new int[12];
		for (int i = 0; i < 3; i++) {
			for (int j = 0; j < 3; j++) {
				back[i * 3 + j] = m[j * 3 + i];
				back[9 + i] -= m[j * 3 + i] * m[9 + j];
			}
		}
		return back;
	}

	/** True for a point of the curve, in the frame of its first end, that is on the face of the second. */
	static boolean pastEdge(@Nullable SeamLayout layout, Vec3 pos) {
		int face = layout == null ? -1 : CubeTracks.face(layout, pos);
		return face >= 0 && face != SeamLayout.SPACE && layout.pastWedge(face, pos.x, pos.y, pos.z) > 0.0;
	}

	/** Where a point of the curve is stored. */
	static Vec3 stored(@Nullable SeamLayout layout, int[] motion, Vec3 pos) {
		return pastEdge(layout, pos) ? SeamInteraction.move(motion, pos) : pos;
	}

	/** The same curve as one of the face of {@code near} alone, for the code of Create that draws lines along it. */
	static BezierConnection shown(SeamLayout layout, BezierConnection curve, Vec3 near) {
		Couple<Vec3> starts = curve.starts;
		Couple<Vec3> axes = Couple.create(null, null);
		Couple<Vec3> ups = Couple.create(null, null);
		for (boolean first : new boolean[] {true, false}) {
			Vec3 at = starts.get(first);
			axes.set(first, SeamInteraction.turnIntoRegionOf(layout, curve.axes.get(first), at.x, at.z, near.x, near.z));
			ups.set(first, SeamInteraction.turnIntoRegionOf(layout, curve.normals.get(first), at.x, at.z, near.x, near.z));
		}
		return new BezierConnection(curve.bePositions, starts.map(at -> CubeTracks.shown(layout, at, near)), axes, ups, curve.primary, curve.hasGirder, curve.getMaterial());
	}

	/**
	 * What a click with a track on another face than that of the picked track leads to. The curve is as wide as it fits
	 * between the two, and level tracks go up to it on the side that has more room.
	 */
	record Plan(@Nullable String refused, double distanceSqr, @Nullable ConnectingFrom from, @Nullable Vec3 way2, BlockState state2, int extent1, int extent2, int[] motion) {
		/** A train tilts by a quarter turn within the curve. */
		private static final double SHARPEST = 3.0;

		private static Plan refuse(String why, BlockState state2, int[] motion) {
			return new Plan(why, 0.0, null, null, state2, 0, 0, motion);
		}

		public static @Nullable Plan of(Level level, @Nullable ConnectingFrom from, BlockPos pos2, BlockState state2) {
			SeamLayout layout = AcrossEdges.layout(level);
			int[] m = layout == null || from == null ? null : SeamInteraction.blockMotion(layout, from.pos(), pos2);
			if (m == null) {
				return null;
			}
			int[] back = SeamInteraction.blockMotion(layout, pos2, from.pos());
			// Each track goes on into the up of the other face.
			Vec3 way1 = SeamInteraction.rotate(back, UP);
			Vec3 way2 = SeamInteraction.rotate(m, UP);
			if (way1.y != 0.0) {
				return refuse("turn_90", state2, m);
			}
			BlockPos pos1 = from.pos();
			BlockState state1 = level.getBlockState(pos1);
			if (!(level.getBlockState(pos2).getBlock() instanceof ITrackBlock) && state2.hasProperty(TrackBlock.SHAPE)) {
				state2 = state2.setValue(TrackBlock.SHAPE, way2.x != 0.0 ? TrackShape.XO : TrackShape.ZO);
			}
			if (!runsAlong(level, pos1, state1, way1) || !runsAlong(level, pos2, state2, way2)) {
				return refuse("cubism.straight_over_edge", state2, m);
			}
			Vec3 end1 = ((ITrackBlock) state1.getBlock()).getCurveStart(level, pos1, state1, way1);
			Vec3 end2 = ((ITrackBlock) state2.getBlock()).getCurveStart(level, pos2, state2, way2);
			Vec3 between = SeamInteraction.move(back, end2).subtract(end1);
			double ahead = between.dot(way1);
			double down = -between.y;
			if (between.subtract(way1.scale(ahead)).horizontalDistanceSqr() > 1.0E-4) {
				return refuse("cubism.straight_over_edge", state2, m);
			}
			double limit = AllConfigs.server().trains.maxTrackPlacementLength.get();
			if (between.lengthSqr() > limit * limit) {
				return refuse("too_far", state2, m);
			}
			double radius = Math.min(ahead, down);
			Vec3 more1 = way1.scale(ahead - radius);
			Vec3 more2 = way2.scale(down - radius);
			// With the ground of the two faces at different heights, the end of a small curve is already on the other face.
			if (radius < SHARPEST || pastEdge(layout, end1.add(more1)) || pastEdge(layout, end2.add(more2))) {
				return refuse("too_sharp", state2, m);
			}
			return new Plan(null, between.lengthSqr(), new ConnectingFrom(pos1, way1, UP, end1), way2, state2,
				(int) Math.round(ahead - radius), (int) Math.round(down - radius), m);
		}

		private static boolean runsAlong(Level level, BlockPos pos, BlockState state, Vec3 way) {
			if (!(state.getBlock() instanceof ITrackBlock track)) {
				return false;
			}
			List<Vec3> axes = track.getTrackAxes(level, pos, state);
			return axes.size() == 1 && Math.abs(axes.getFirst().dot(way)) > 0.999 && axes.getFirst().lengthSqr() < 1.001;
		}
	}
}

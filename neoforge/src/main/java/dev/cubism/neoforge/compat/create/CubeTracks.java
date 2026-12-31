package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import com.simibubi.create.content.trains.track.ITrackBlock;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tracks that meet at an edge of the cube. The ground of two faces ends at one line, and so do the tracks on it: the end
 * of a track that runs straight at the edge is the same point as the end of the track that goes on down the next face. In
 * storage they are two points, joined in the graph of the tracks by an edge without a length, as Create joins the tracks
 * on the two sides of a portal.
 */
public final class CubeTracks {
	/** This far from an edge, in blocks, the up of a track starts to lean over, so that a bogey rolls around the corner. */
	private static final double LEAN = 2.0;

	/** How high the point that a carriage turns about is over its place. */
	private static final double PIVOT = 0.5;
	private static final double CLOSE = 16.0;
	private static final double FAR = 32.0;

	private CubeTracks() {}

	/** True for the two ends of tracks that meet at an edge of the cube. */
	public static boolean meetAtEdge(TrackNodeLocation a, TrackNodeLocation b) {
		// A straight piece of track is at most a chunk long, and two faces lie much farther apart.
		if (Math.abs(a.getX() - b.getX()) < 128 || a.dimension == null || !a.dimension.equals(b.dimension)) {
			return false;
		}
		SeamLayout layout = SeamLayout.ofAnyLevel(a.dimension);
		return layout != null && face(layout, a.getLocation()) != face(layout, b.getLocation());
	}

	public static int face(SeamLayout layout, Vec3 pos) {
		return SeamInteraction.regionFace(layout, pos.x, pos.z);
	}

	/** Where a node lies on the cube, from its center, or {@code pos} in a level without one. */
	public static Vec3 onCube(TrackNodeLocation node, Vec3 pos) {
		SeamLayout layout = node.dimension == null ? null : SeamLayout.ofAnyLevel(node.dimension);
		int face = layout == null ? -1 : face(layout, pos);
		return face < 0 ? pos : layout.cubeOffset(face, pos.x, pos.y, pos.z);
	}

	/** The level way over the edge that a point lies on, or null for a point that is on no edge or in a corner. */
	private static @Nullable Vec3 wayOut(SeamLayout layout, Vec3 pos) {
		int face = face(layout, pos);
		if (face < 0 || face == SeamLayout.SPACE || Math.abs(layout.pastWedge(face, pos.x, pos.y, pos.z)) > 1.0E-3) {
			return null;
		}
		double x = pos.x - layout.offsetX(face) - 0.5;
		double z = pos.z - 0.5;
		if (Math.abs(Math.abs(x) - Math.abs(z)) < 1.0) {
			return null;
		}
		return Math.abs(x) > Math.abs(z) ? new Vec3(Math.signum(x), 0.0, 0.0) : new Vec3(0.0, 0.0, Math.signum(z));
	}

	/** The face over the edge in the way {@code out}: the one whose up it turns into. */
	private static int faceOver(SeamLayout layout, int face, Vec3 out) {
		for (int other = 0; other < SeamLayout.FACES.length; other++) {
			if (layout.sharesSeam(face, other) && SeamInteraction.rotate(layout.motion(face, other), out).y > 0.5) {
				return other;
			}
		}
		throw new IllegalStateException("No face over an edge of face " + face);
	}

	/** The way a train goes at the end {@code at} of a track, over the edge to {@code other} or, for {@code arrives}, away from it. */
	public static Vec3 wayOver(TrackNodeLocation at, boolean arrives) {
		SeamLayout layout = SeamLayout.ofAnyLevel(at.dimension);
		Vec3 out = layout == null ? null : wayOut(layout, at.getLocation());
		return out == null ? Vec3.ZERO : arrives ? out.reverse() : out;
	}

	/** The end of the track of the next face that meets a track which ends at {@code end}, or null. */
	public static @Nullable DiscoveredLocation across(Level level, TrackNodeLocation end) {
		SeamLayout layout = level instanceof ServerLevel server ? SeamLayout.of(server) : null;
		Vec3 out = layout == null ? null : wayOut(layout, end.getLocation());
		return out == null || trackEndingAt(level, end, out) == null ? null : twin(level, end);
	}

	/** The same without the track that ends at {@code end}, for when it was just removed. */
	public static @Nullable DiscoveredLocation twin(Level level, TrackNodeLocation end) {
		SeamLayout layout = level instanceof ServerLevel server ? SeamLayout.of(server) : null;
		Vec3 here = end.getLocation();
		Vec3 out = layout == null || end.yOffsetPixels != 0 ? null : wayOut(layout, here);
		if (out == null) {
			return null;
		}
		int face = face(layout, here);
		int[] m = layout.motion(face, faceOver(layout, face, out));
		Vec3 there = SeamInteraction.move(m, here);
		Vec3 on = SeamInteraction.rotate(m, new Vec3(0.0, -1.0, 0.0));
		DiscoveredLocation twin = new DiscoveredLocation(level, there);
		ITrackBlock track = trackEndingAt(level, twin, on);
		return track == null ? null : twin.forceNode().withNormal(new Vec3(0.0, 1.0, 0.0)).withDirection(on).materials(track.getMaterial(), track.getMaterial());
	}

	/** The track that ends at a point and runs level along {@code way}. A track at an angle to the edge would have to twist. */
	private static @Nullable ITrackBlock trackEndingAt(Level level, TrackNodeLocation end, Vec3 way) {
		Vec3 at = end.getLocation();
		for (BlockPos pos : end.allAdjacent()) {
			BlockState state = level.getBlockState(pos);
			if (!(state.getBlock() instanceof ITrackBlock track)) {
				continue;
			}
			for (Vec3 axis : track.getTrackAxes(level, pos, state)) {
				Vec3 half = axis.scale(0.5);
				Vec3 center = Vec3.atBottomCenterOf(pos);
				if (axis.y == 0.0 && Math.abs(axis.normalize().dot(way)) > 0.99
					&& (at.distanceToSqr(center.add(half)) < 1.0E-4 || at.distanceToSqr(center.subtract(half)) < 1.0E-4)) {
					return track;
				}
			}
		}
		return null;
	}

	/**
	 * The up of a track {@code t} of the way along {@code edge}. Wheels stand one block over the track, so at a sharp corner
	 * they would jump. Toward an edge the up leans over, and on the line itself it is the same from both faces.
	 */
	public static Vec3 up(@Nullable TrackGraph graph, TrackEdge edge, double t, Vec3 up) {
		if (graph == null || edge.isTurn() || edge.isInterDimensional()) {
			return up;
		}
		double length = edge.getLength();
		Vec3 leaned = lean(graph, edge.node1, t * length, length, up);
		return leaned == up ? lean(graph, edge.node2, (1.0 - t) * length, length, up) : leaned;
	}

	private static Vec3 lean(TrackGraph graph, TrackNode node, double distance, double length, Vec3 up) {
		double reach = Math.min(LEAN, length);
		if (distance >= reach || SeamLayout.ofAnyLevel(node.getLocation().dimension) == null) {
			return up;
		}
		Vec3 out = wayOver(node.getLocation(), false);
		if (out == Vec3.ZERO || graph.getConnectionsFrom(node).values().stream().noneMatch(TrackEdge::isInterDimensional)) {
			return up;
		}
		double part = 1.0 - Math.max(distance, 0.0) / reach;
		return up.add(out.scale(part)).normalize();
	}

	/** 1 for a place close to an edge, where a train can lean over it, and less with the distance down to 0. */
	public static double nearEdge(SeamLayout layout, Vec3 pos) {
		int face = face(layout, pos);
		return face < 0 || face == SeamLayout.SPACE ? 0.0 : Mth.clamp((FAR + layout.pastWedge(face, pos.x, pos.y, pos.z)) / (FAR - CLOSE), 0.0, 1.0);
	}

	/**
	 * Create turns the body of a carriage about a point straight above the place of its first bogey. In the frame of the next
	 * face that point lies another way, and the body jumped at an edge. There the point lies along the up of the carriage, as
	 * the bogey under it does. This is how far it moves for that.
	 */
	public static Vec3 pivot(OrientedContraptionEntity contraption, float partialTicks) {
		SeamLayout layout = contraption instanceof CarriageContraptionEntity ? AcrossEdges.layout(contraption.level()) : null;
		double part = layout == null ? 0.0 : nearEdge(layout, contraption.position());
		return part == 0.0 ? Vec3.ZERO : contraption.applyRotation(EdgeCurve.UP, partialTicks).subtract(EdgeCurve.UP).scale(part * PIVOT);
	}

	/** A place of a train in the frame of the face of {@code near}. Both are in {@code dimension}. */
	public static Vec3 shown(@Nullable SeamLayout layout, Vec3 pos, Vec3 near) {
		return layout == null ? pos : SeamInteraction.intoRegionOf(layout, pos, near.x, near.z);
	}
}

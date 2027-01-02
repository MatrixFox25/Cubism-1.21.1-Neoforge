package dev.cubism.neoforge.compat.simulatedcoasters;

import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import dev.silvergold.simulatedcoasters.track.CoasterPeerCurveHandleLengths;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlock;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathEdge;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraph;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathNode;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Tracks over an edge. Each anchor has its tracks in the frame of its own face, so a track over an edge is stored twice: in
 * the frame of either end, with the other end past the edge. What the mod looks up there is the anchor of the next face, as it
 * shows on this one. The graph that the carts run on has all tracks near an edge also in the frame of the next face, so a cart
 * that comes to the next face finds its track there, and so do the carts behind it that are not over the edge yet.
 */
public final class EdgeCoasters {
	/** How far from an edge the tracks are also in the frame of the next face. It is more than the longest track. */
	private static final double REACH = 96.0;

	private EdgeCoasters() {}

	public static boolean pastEdge(@Nullable BlockGetter level, BlockPos pos) {
		return !AcrossEdges.stored(level, pos).equals(pos);
	}

	public static BlockState state(Level level, BlockPos pos, BlockState found) {
		BlockPos owner = AcrossEdges.stored(level, pos);
		BlockState state = owner.equals(pos) ? found : level.getBlockState(owner);
		if (!(state.getBlock() instanceof CoasterAnchorpointBlock)) {
			return found;
		}
		SeamLayout layout = SeamLayout.of(level);
		return SeamStates.turn(layout, state, layout.faceIndexAt(owner.getX()), layout.faceIndexAt(pos.getX()));
	}

	public static @Nullable BlockEntity anchor(Level level, BlockPos pos, @Nullable BlockEntity found) {
		if (found != null) {
			return found;
		}
		BlockPos owner = AcrossEdges.stored(level, pos);
		return !owner.equals(pos) && level.getBlockEntity(owner) instanceof CoasterAnchorpointBlockEntity anchor
			? ((TurnedAnchor) anchor).cubism$shownAt(pos.immutable(), state(level, pos, level.getBlockState(pos)))
			: null;
	}

	/** The anchor that is stored, also for one that only shows at {@code pos}. */
	public static @Nullable CoasterAnchorpointBlockEntity real(Level level, BlockPos pos) {
		return level.getBlockEntity(AcrossEdges.stored(level, pos)) instanceof CoasterAnchorpointBlockEntity anchor ? anchor : null;
	}

	public static BlockPos move(int[] m, BlockPos pos) {
		return BlockPos.containing(SeamInteraction.move(m, Vec3.atCenterOf(pos)));
	}

	public static BezierConnection move(int[] m, BezierConnection curve) {
		BezierConnection moved = new BezierConnection(curve.bePositions.map(pos -> move(m, pos)), curve.starts.map(at -> SeamInteraction.move(m, at)),
			curve.axes.map(way -> SeamInteraction.rotate(m, way)), curve.normals.map(up -> SeamInteraction.rotate(m, up)), curve.isPrimary(), curve.hasGirder,
			curve.getMaterial());
		if (!CoasterPeerCurveHandleLengths.isCoaster(curve)) {
			return moved;
		}
		// The mod keeps the lengths of the handles by the places of the ends, the lower one first. That can be the other one here.
		Couple<Double> lengths = CoasterPeerCurveHandleLengths.getCanonicalLengths(curve);
		if (lengths != null) {
			boolean turned = lowerFirst(curve) != lowerFirst(moved);
			double low = lengths.get(!turned);
			double high = lengths.get(turned);
			Couple<Double> known = CoasterPeerCurveHandleLengths.getCanonicalLengths(moved);
			if (known == null || known.getFirst() != low || known.getSecond() != high) {
				CoasterPeerCurveHandleLengths.putCanonical(moved, low, high);
			}
		}
		return moved;
	}

	private static boolean lowerFirst(BezierConnection curve) {
		return curve.bePositions.getFirst().asLong() <= curve.bePositions.getSecond().asLong();
	}

	private static CoasterPathEdge move(int[] m, CoasterPathEdge edge) {
		return new CoasterPathEdge(move(m, edge.from()), move(m, edge.to()), edge.straightFromWorld() == null ? null : SeamInteraction.move(m, edge.straightFromWorld()),
			edge.straightToWorld() == null ? null : SeamInteraction.move(m, edge.straightToWorld()), edge.bezier() == null ? null : move(m, edge.bezier()),
			edge.rollStart(), edge.rollEnd(), edge.tangentSign());
	}

	/** Puts a track into the graph, on each face that it is near. Both ends of a track over an edge come with it, so it can be there already. */
	public static void add(Level level, CoasterPathGraph graph, CoasterPathEdge edge) {
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout == null || !layout.inRegion(edge.from().getX(), edge.from().getZ())) {
			graph.addEdge(edge);
			return;
		}
		int[] home = SeamInteraction.blockMotion(layout, edge.from(), SeamInteraction.owner(layout, edge.from()));
		CoasterPathEdge own = home == null ? edge : move(home, edge);
		addOnce(graph, own);
		for (int[] m : besides(layout, own.from(), REACH)) {
			addOnce(graph, move(m, own));
		}
	}

	private static void addOnce(CoasterPathGraph graph, CoasterPathEdge edge) {
		if (graph.edges().stream().noneMatch(other -> other.from().equals(edge.from()) && other.to().equals(edge.to()))) {
			BezierConnection curve = edge.bezier();
			graph.upsertNode(new CoasterPathNode(edge.from(), curve.normals.getFirst()));
			graph.upsertNode(new CoasterPathNode(edge.to(), curve.normals.getSecond()));
			graph.addEdge(edge);
		}
	}

	/** The motions to the faces whose edge is near. */
	private static List<int[]> besides(SeamLayout layout, BlockPos pos, double reach) {
		List<int[]> motions = new ArrayList<>();
		int face = layout.faceIndexAt(pos.getX());
		for (int other = 0; other < SeamLayout.FACES.length; other++) {
			if (!layout.sharesSeam(face, other)) {
				continue;
			}
			int[] m = layout.motion(face, other);
			Vec3 shown = SeamInteraction.move(m, Vec3.atCenterOf(pos));
			if (layout.pastWedge(other, shown.x, shown.y, shown.z) < reach) {
				motions.add(m);
			}
		}
		return motions;
	}

	/** Where the anchors are stored, without those that only show. */
	public static Set<BlockPos> stored(Level level, Collection<BlockPos> anchors) {
		Set<BlockPos> stored = new HashSet<>();
		anchors.forEach(pos -> stored.add(AcrossEdges.stored(level, pos)));
		return stored;
	}

	/** The anchors, and the places where they show on the next faces. */
	public static Set<BlockPos> everywhere(Level level, Set<BlockPos> anchors) {
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout == null) {
			return anchors;
		}
		Set<BlockPos> all = new HashSet<>(anchors);
		for (BlockPos pos : anchors) {
			if (layout.inRegion(pos.getX(), pos.getZ())) {
				// The other end of its track can be as far again from the edge.
				besides(layout, pos, 2.0 * REACH).forEach(m -> all.add(move(m, pos)));
			}
		}
		return all;
	}

	/** The same track in the frame of its other end, or null when both are on one face. */
	public static @Nullable BezierConnection fromTheNextFace(Level level, BezierConnection curve) {
		for (BlockPos end : curve.bePositions) {
			int[] m = AcrossEdges.motion(level, end, AcrossEdges.stored(level, end));
			if (m != null) {
				return move(m, curve);
			}
		}
		return null;
	}
}

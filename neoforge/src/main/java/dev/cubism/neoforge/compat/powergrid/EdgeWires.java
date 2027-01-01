package dev.cubism.neoforge.compat.powergrid;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;

/**
 * The wires of Create: Power Grid between two faces. The electricity goes from one end to the other wherever they are. What
 * shows is an entity with a place, so a wire lives in the frame of one face and has its far end past the wedge of that.
 */
public final class EdgeWires {
	private EdgeWires() {}

	/** The motion from the face of one place to that of another, or null on one face. */
	public static int @Nullable [] motion(@Nullable Level level, Vec3 from, Vec3 to) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null ? null : SeamInteraction.regionMotion(layout, from.x, from.z, to.x, to.z);
	}

	/** Where a place shows on the face of {@code near}. */
	public static Vec3 shown(@Nullable Level level, Vec3 pos, Vec3 near) {
		int[] m = motion(level, pos, near);
		return m == null ? pos : SeamInteraction.move(m, pos);
	}

	/**
	 * True when a wire has to start at its second end. Its entity is halfway between the ends, at the height of the first.
	 * Over an edge that can be past the wedge, in a chunk that no face needs, but never from both ends.
	 */
	public static boolean startsAtSecond(Level level, Vec3 first, Vec3 second) {
		int[] m = motion(level, second, first);
		if (m == null) {
			return false;
		}
		SeamLayout layout = AcrossEdges.layout(level);
		Vec3 there = SeamInteraction.move(m, second);
		return layout.pastWedge(SeamInteraction.regionFace(layout, first.x, first.z), (first.x + there.x) / 2.0, first.y, (first.z + there.z) / 2.0) > 0.0;
	}

	private static final ThreadLocal<BlockHitResult> CLICKED = new ThreadLocal<>();

	/** Runs the handlers of a click on a block, which can ask for it with {@link #clicked}. */
	public static <T> T whileClicked(BlockHitResult hit, Supplier<T> handlers) {
		CLICKED.set(hit);
		try {
			return handlers.get();
		} finally {
			CLICKED.remove();
		}
	}

	/**
	 * What the player clicked, for a look that Power Grid takes again. That look found a block across an edge at a place past
	 * the wedge, and on a server it starts at the eye of vanilla, not at the camera that leans near an edge.
	 */
	public static HitResult clicked(Level level, HitResult looked) {
		BlockHitResult hit = CLICKED.get();
		return hit == null || AcrossEdges.layout(level) == null ? looked : hit;
	}

	/** The pieces of a wire along blocks on the face of {@code from}, as the face of {@code to} has them. */
	public static List<BlockWireEntity.Point> turned(Level level, List<BlockWireEntity.Point> points, Vec3 from, Vec3 to) {
		int[] m = motion(level, from, to);
		return m == null ? points : turned(points, m);
	}

	private static List<BlockWireEntity.Point> turned(List<BlockWireEntity.Point> points, int[] m) {
		return points.stream().map(point -> new BlockWireEntity.Point(SeamInteraction.rotate(m, point.direction), point.gridLength)).toList();
	}

	/** The face that the start of a wire along blocks belongs to, or -1 when it is the one it is stored in. */
	public static int otherFace(BlockWireEntity wire) {
		SeamLayout layout = AcrossEdges.layout(wire.level());
		return layout == null ? -1 : layout.crossingFace(wire.getX(), wire.getY(), wire.getZ(), 0.0);
	}

	/** Moves a new wire along blocks that starts past the wedge to the face of its start, as what was cut off over the edge. */
	public static void startOnOwnFace(BlockWireEntity wire) {
		int face = otherFace(wire);
		if (face < 0) {
			return;
		}
		SeamLayout layout = AcrossEdges.layout(wire.level());
		int[] m = layout.motion(SeamInteraction.regionFace(layout, wire.getX(), wire.getZ()), face);
		Vec3 start = SeamInteraction.move(m, wire.position());
		wire.setPosRaw(start.x, start.y, start.z);
		List<BlockWireEntity.Point> segments = turned(wire.segments, m);
		wire.segments.clear();
		wire.segments.addAll(segments);
	}
}

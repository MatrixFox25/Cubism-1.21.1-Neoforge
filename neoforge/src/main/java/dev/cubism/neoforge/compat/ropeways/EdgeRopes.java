package dev.cubism.neoforge.compat.ropeways;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.liukrast.ropeways.world.level.ropeway.RopeCircuit;
import net.liukrast.ropeways.world.level.ropeway.RopeGeometry;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Ropes over an edge. Ropeways works out the way of a rope from all wheels at once, so they come into one frame: that of the
 * first wheel of a circuit, or of the wheel that is asked about. A node keeps the position where its wheel is stored. Up is
 * another way on each face, and a rope lies on top of its sheaves and a cabin hangs under it, so the path is also worked out in
 * the frame of each other face.
 */
public final class EdgeRopes {
	private EdgeRopes() {}

	public static RopeNode turned(@Nullable BlockGetter level, RopeNode node, Vec3i from, Vec3i to) {
		int[] m = AcrossEdges.motion(level, from, to);
		return m == null ? node : move(m, node);
	}

	public static List<RopeNode> turned(@Nullable BlockGetter level, List<RopeNode> nodes, Vec3i from, Vec3i to) {
		int[] m = nodes.isEmpty() ? null : AcrossEdges.motion(level, from, to);
		return m == null ? nodes : move(m, nodes);
	}

	public static RopeGeometry.@Nullable Wrap turned(@Nullable BlockGetter level, RopeGeometry.@Nullable Wrap wrap, Vec3i from, Vec3i to) {
		int[] m = wrap == null ? null : AcrossEdges.motion(level, from, to);
		return m == null ? wrap : new RopeGeometry.Wrap(SeamInteraction.move(m, wrap.in()), SeamInteraction.move(m, wrap.out()), SeamInteraction.move(m, wrap.center()),
			SeamInteraction.rotate(m, wrap.radial()), SeamInteraction.rotate(m, wrap.side()), wrap.radius(), wrap.angle(),
			wrap.corners() == null ? null : wrap.corners().stream().map(corner -> SeamInteraction.move(m, corner)).toList());
	}

	public static Vec3 rotated(@Nullable BlockGetter level, Vec3 way, Vec3i from, Vec3i to) {
		int[] m = AcrossEdges.motion(level, from, to);
		return m == null ? way : SeamInteraction.rotate(m, way);
	}

	public static Direction.Axis rotated(@Nullable BlockGetter level, Direction.Axis axis, Vec3i from, Vec3i to) {
		return AcrossEdges.turn(level, from, to, Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis();
	}

	public static List<RopeNode> move(int[] m, List<RopeNode> nodes) {
		return nodes.stream().map(node -> move(m, node)).toList();
	}

	private static RopeNode move(int[] m, RopeNode node) {
		RopeNode moved = new RopeNode(node.pos(), SeamInteraction.move(m, node.center()), SeamInteraction.rotate(m, node.axis()), node.radius(), node.speedFactor(),
			node.driver(), node.sides(), node.cornerRadius(), node.virtual(), node.side() == null ? null : SeamInteraction.rotate(m, node.side()));
		((TurnedNode) (Object) moved).cubism$turn(after(turn(node), m));
		return moved;
	}

	public static int @Nullable [] turn(RopeNode node) {
		return ((TurnedNode) (Object) node).cubism$turn();
	}

	/** One rotation after another, or null when they cancel out. */
	private static int @Nullable [] after(int @Nullable [] first, int[] m) {
		int[] both = new int[9];
		for (int i = 0; i < 9; i++) {
			int row = i / 3 * 3;
			int column = i % 3;
			both[i] = first == null ? m[i] : m[row] * first[column] + m[row + 1] * first[column + 3] + m[row + 2] * first[column + 6];
		}
		return Arrays.equals(both, new int[] {1, 0, 0, 0, 1, 0, 0, 0, 1}) ? null : both;
	}

	/** Turns back a rotation, about the corner of the world. */
	public static int[] back(int[] turn) {
		return new int[] {turn[0], turn[3], turn[6], turn[1], turn[4], turn[7], turn[2], turn[5], turn[8], 0, 0, 0};
	}

	/** The path in the frame of the face that has a place. */
	public static RopePath near(@Nullable BlockGetter level, RopePath path, Vec3 pos) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null || !layout.inRegion(Mth.floor(pos.x), Mth.floor(pos.z)) ? path : on(layout, path, SeamInteraction.regionFace(layout, pos.x, pos.z));
	}

	/** The path in the frame of the face that it goes over at {@code s}. */
	public static RopePath at(@Nullable BlockGetter level, RopePath path, double s) {
		return near(level, path, AcrossEdges.stored(level, path.point(s)));
	}

	/** The wheels of a circuit on the face that has a place. */
	public static List<RopeNode> near(@Nullable BlockGetter level, RopeCircuit circuit, Vec3 pos) {
		RopePath near = near(level, circuit.path(), pos);
		return near == circuit.path() ? circuit.nodes() : ((CubePath) near).cubism$nodes();
	}

	private static RopePath on(SeamLayout layout, RopePath path, int face) {
		CubeRope rope = ((CubePath) path).cubism$rope();
		if (rope == null) {
			List<RopeNode> nodes = ((CubePath) path).cubism$nodes();
			BlockPos first = nodes.isEmpty() || !path.isValid() ? null : nodes.getFirst().pos();
			int home = first == null || !layout.inRegion(first.getX(), first.getZ()) ? face : layout.faceIndexAt(first.getX());
			if (home == face) {
				return path;
			}
			rope = new CubeRope(layout, path, home);
		}
		return rope.on(face);
	}
}

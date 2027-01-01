package dev.cubism.neoforge.compat.create_hypertube;

import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Tubes over an edge. A curve of Hypertubes holds both ends, and it is measured, saved and drawn in the frame of the first.
 * So its far end is kept where it shows on the face of the first one, and turned back where the block there is looked for.
 */
public final class EdgeTubes {
	/** A rider has its feet this far under the middle of the tube. */
	private static final Vec3 UNDER = new Vec3(0.0, 0.25, 0.0);

	private EdgeTubes() {}

	/** The far end of a new curve, as the face of the first one has it. */
	public static @Nullable SimpleConnection shown(BlockGetter level, SimpleConnection from, @Nullable SimpleConnection to) {
		int[] m = to == null ? null : AcrossEdges.motion(level, to.pos(), from.pos());
		return m == null ? to : new SimpleConnection(AcrossEdges.shown(level, to.pos(), from.pos()), SeamInteraction.rotate(m, to.direction()), to.offset());
	}

	/** The far end of a curve, as the face of its own block has it. */
	public static @Nullable SimpleConnection end(BlockGetter level, BezierConnection curve) {
		SimpleConnection to = curve.getToPos();
		BlockPos owner = to == null ? null : owner(level, to.pos());
		return to == null || owner.equals(to.pos()) ? to : new SimpleConnection(owner, AcrossEdges.turn(level, to.pos(), owner, to.direction()), to.offset());
	}

	/** Where a block is stored, also while that chunk is not loaded. */
	public static BlockPos owner(BlockGetter level, BlockPos pos) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null || !layout.inRegion(pos.getX(), pos.getZ()) ? pos : SeamInteraction.owner(layout, pos);
	}

	/** A place on the face that holds the block there. */
	public static Vec3 owner(BlockGetter level, Vec3 pos) {
		return AcrossEdges.shown(level, pos, Vec3.atCenterOf(owner(level, BlockPos.containing(pos))));
	}

	/** Each block where it is stored. Near the corner, two places can be one block. */
	public static List<BlockPos> owners(BlockGetter level, List<BlockPos> blocks) {
		return AcrossEdges.layout(level) == null ? blocks : blocks.stream().map(pos -> owner(level, pos)).distinct().toList();
	}

	/** The open sides of the tube at {@code pos}, which can lie over an edge, in the frame of that position. */
	public static List<Direction> sides(BlockGetter level, BlockPos pos, List<Direction> sides) {
		int[] m = AcrossEdges.motion(level, AcrossEdges.real(level, pos), pos);
		return m == null ? sides : sides.stream().map(side -> SeamInteraction.rotate(m, side)).toList();
	}

	/** Feet of a rider on the face of {@code near}. The body turns about the middle of the tube. */
	public static Vec3 feet(BlockGetter level, Vec3 feet, Vec3 near) {
		int[] m = AcrossEdges.motion(level, feet, near);
		return m == null ? feet : SeamInteraction.move(m, feet.add(UNDER)).subtract(UNDER);
	}

	public static Vec3 turn(BlockGetter level, Vec3 from, Vec3 to, Vec3 direction) {
		int[] m = AcrossEdges.motion(level, from, to);
		return m == null ? direction : SeamInteraction.rotate(m, direction);
	}
}

package dev.cubism.neoforge.compat.verticalchainconveyors;

import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Two wheels on two faces, where at least one does not lie flat on its face. The math of the mod takes both wheels in one
 * frame, and for wheels across each other it also looks at the signs of the way between them. So both ends of a chain take the
 * frame of the same face, and turn what comes out into their own.
 *
 * @param source where the first wheel shows in that frame
 * @param way from there to the second
 * @param in the motion from the first wheel into the frame, or null, and {@code out} the one back
 * @param targetIn the same for the second wheel
 */
public record EdgeWheels(BlockPos source, BlockPos way, Direction sourceFacing, Direction targetFacing, int @Nullable [] in, int @Nullable [] out,
	int @Nullable [] targetIn, int @Nullable [] targetOut) {

	/** Null for wheels of one face, and for two flat ones, which are those of Create. */
	public static @Nullable EdgeWheels of(@Nullable BlockGetter level, BlockPos pos, BlockPos connection, Direction facing, Direction targetFacing) {
		BlockPos there = pos.offset(connection);
		if (facing == Direction.DOWN && targetFacing == Direction.DOWN || AcrossEdges.motion(level, pos, there) == null) {
			return null;
		}
		SeamLayout layout = AcrossEdges.layout(level);
		BlockPos frame = layout.faceIndexAt(pos.getX()) < layout.faceIndexAt(there.getX()) ? pos : there;
		BlockPos source = AcrossEdges.shown(level, pos, frame);
		return new EdgeWheels(source, AcrossEdges.shown(level, there, frame).subtract(source), AcrossEdges.turn(level, pos, frame, facing), AcrossEdges.turn(level, there, frame, targetFacing),
			AcrossEdges.motion(level, pos, frame), AcrossEdges.motion(level, frame, pos), AcrossEdges.motion(level, there, frame), AcrossEdges.motion(level, frame, there));
	}

	/** A speed is about the positive way of an axis, which can be the negative way of an axis of the other frame. */
	private static boolean flips(int @Nullable [] m, Direction facing) {
		return m != null && SeamInteraction.rotate(m, Direction.fromAxisAndDirection(facing.getAxis(), Direction.AxisDirection.POSITIVE)).getAxisDirection() == Direction.AxisDirection.NEGATIVE;
	}

	private static Vec3 move(int @Nullable [] m, Vec3 v) {
		return m == null ? v : SeamInteraction.move(m, v);
	}

	/** An angle on a wheel, as the other frame has it. */
	private static float angle(int @Nullable [] m, Direction facing, float angle) {
		if (m == null) {
			return angle;
		}
		Vec3 radius = SeamInteraction.rotate(m, VCCChainConveyorMath.rotateDegrees(VCCChainConveyorMath.connectionBaseVec(facing.getAxis(), 1.0), angle, facing.getAxis()));
		double radians = switch (SeamInteraction.rotate(m, facing).getAxis()) {
			case X -> Math.atan2(radius.z, radius.y);
			case Y -> Math.atan2(radius.x, radius.z);
			case Z -> Math.atan2(radius.y, radius.x);
		};
		return VCCChainConveyorMath.wrapAngle((float) Math.toDegrees(radians));
	}

	private boolean reversed(boolean reversed) {
		return reversed ^ flips(this.out, this.sourceFacing);
	}

	private VCCChainConveyorMath.ConnectionStats turn(VCCChainConveyorMath.ConnectionStats stats, int @Nullable [] m, float angle) {
		return new VCCChainConveyorMath.ConnectionStats(angle, stats.chainLength(), move(m, stats.start()), move(m, stats.end()));
	}

	public float speedModifier() {
		float modifier = VCCChainConveyorMath.rotationSpeedModifier(this.way, this.sourceFacing, this.targetFacing);
		return flips(this.out, this.sourceFacing) ^ flips(this.targetOut, this.targetFacing) ? -modifier : modifier;
	}

	public boolean runReversed(boolean reversed, boolean powered) {
		return this.reversed(VCCChainConveyorMath.effectiveConnectionReversed(this.way, this.sourceFacing, this.targetFacing, this.reversed(reversed), powered));
	}

	public VCCChainConveyorMath.ConnectionStats stats(boolean reversed) {
		VCCChainConveyorMath.ConnectionStats stats = VCCChainConveyorMath.calculateConnectionStats(this.source, this.way, this.sourceFacing, this.targetFacing, this.reversed(reversed));
		return this.turn(stats, this.out, angle(this.out, this.sourceFacing, stats.tangentAngle()));
	}

	/** The angle at which a package comes to the second wheel, on the face of that. */
	public float entryAngle(boolean reversed) {
		return angle(this.targetOut, this.targetFacing, VCCChainConveyorMath.targetEntryAngle(this.way.multiply(-1), this.sourceFacing, this.targetFacing, this.reversed(reversed)));
	}

	public void forPoints(boolean reversed, VCCChainConveyorMath.ConnectionStats stats, int positions, Consumer<Vec3> callback) {
		VCCChainConveyorMath.forPointsAlongChains(this.source, this.sourceFacing, this.targetFacing, this.way, this.reversed(reversed), this.turn(stats, this.in, stats.tangentAngle()), positions,
			point -> callback.accept(move(this.out, point)));
	}

	public VCCChainConveyorMath.ChainRuns runs(boolean reversed, VCCChainConveyorMath.ConnectionStats stats) {
		VCCChainConveyorMath.ChainRuns runs = VCCChainConveyorMath.chainRuns(this.source, this.sourceFacing, this.targetFacing, this.way, this.reversed(reversed), this.turn(stats, this.in, stats.tangentAngle()));
		return new VCCChainConveyorMath.ChainRuns(move(this.out, runs.firstStart()), move(this.out, runs.firstEnd()), move(this.out, runs.secondStart()), move(this.out, runs.secondEnd()));
	}

	public VCCChainConveyorMath.ConnectionValidation validation() {
		return VCCChainConveyorMath.connectionValidation(this.way, this.sourceFacing, this.targetFacing);
	}
}

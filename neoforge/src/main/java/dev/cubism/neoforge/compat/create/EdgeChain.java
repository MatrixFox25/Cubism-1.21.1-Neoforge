package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import dev.cubism.seam.SeamInteraction;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;

/**
 * The chains between two chain conveyors on two faces. A conveyor knows the other one by the difference of their places. In
 * storage that finds it on any face, so it stays as it is, and only what is measured from it goes over the edge.
 */
public final class EdgeChain {
	private static final float BRANCH = 35.0F;

	private EdgeChain() {}

	/** The way to the other conveyor in the frame of the one at {@code pos}. */
	public static BlockPos way(BlockGetter level, BlockPos pos, BlockPos connection) {
		BlockPos there = pos.offset(connection);
		return AcrossEdges.motion(level, pos, there) == null ? connection : AcrossEdges.shown(level, there, pos).subtract(pos);
	}

	public static boolean over(BlockGetter level, BlockPos pos, BlockPos connection) {
		return AcrossEdges.motion(level, pos, pos.offset(connection)) != null;
	}

	private static float angle(float angle) {
		return Mth.positiveModulo(angle, 360.0F);
	}

	/** The angle at which the chain leaves the wheel at {@code pos}. */
	private static float leaving(BlockGetter level, BlockPos pos, BlockPos connection, boolean reversed) {
		BlockPos way = way(level, pos, connection);
		return angle((float) Math.toDegrees(Mth.atan2(way.getX(), way.getZ())) - (reversed ? -BRANCH : BRANCH));
	}

	/** The angle at which the chain comes to the wheel of the other conveyor, as the face of that has it. */
	public static float arriving(BlockGetter level, BlockPos pos, BlockPos connection, boolean reversed) {
		return leaving(level, pos.offset(connection), connection.multiply(-1), !reversed);
	}

	private static Vec3 rim(BlockPos pos, float angle) {
		return Vec3.atBottomCenterOf(pos).add(VecHelper.rotate(new Vec3(0.0, 0.0, 1.25), angle, Direction.Axis.Y)).add(0.0, 6.0 / 16.0, 0.0);
	}

	public static ChainConveyorBlockEntity.ConnectionStats stats(BlockGetter level, BlockPos pos, BlockPos connection, boolean reversed) {
		float angle = leaving(level, pos, connection, reversed);
		BlockPos there = pos.offset(connection);
		Vec3 start = rim(pos, angle);
		Vec3 end = SeamInteraction.move(AcrossEdges.motion(level, there, pos), rim(there, arriving(level, pos, connection, reversed)));
		return new ChainConveyorBlockEntity.ConnectionStats(angle, (float) start.distanceTo(end), start, end);
	}
}

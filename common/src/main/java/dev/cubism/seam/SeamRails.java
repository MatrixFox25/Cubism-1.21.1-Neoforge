package dev.cubism.seam;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** Rails that meet across an edge. The minecarts that ride over it come with the crossing of entities. */
public final class SeamRails {
	private SeamRails() {}

	/** The way away from the edge on the face {@code to}, for something that comes from the face {@code from}: the down of {@code from}, turned. */
	public static Vec3 awayFromEdge(SeamLayout layout, int from, int to) {
		return SeamInteraction.rotate(layout.motion(from, to), new Vec3(0.0, -1.0, 0.0));
	}

	/**
	 * The rail of the next face that a rail at {@code rail} meets across the edge on its side {@code way}, or null. As
	 * in vanilla, the neighbor rail is beside it, one block up or one block down. Past the wedge, those cells are read
	 * at their owners. A rail on this face there is a vanilla neighbor, and the result is null.
	 */
	public static @Nullable BlockPos railMeeting(ServerLevel level, SeamLayout layout, BlockPos rail, Direction way) {
		BlockPos next = rail.relative(way);
		for (BlockPos cell : List.of(next, next.above(), next.below())) {
			BlockPos owner = SeamInteraction.loadedOwner(level, layout, cell);
			if (owner != null && BaseRailBlock.isRail(level.getBlockState(owner))) {
				return owner == cell ? null : owner;
			}
		}
		return null;
	}

	/** The side of the rail at {@code across} that faces the edge it shares with the face of {@code from}. */
	public static Direction towardEdge(SeamLayout layout, BlockPos from, BlockPos across) {
		Vec3 away = awayFromEdge(layout, layout.faceIndexAt(from.getX()), layout.faceIndexAt(across.getX()));
		return Direction.getNearest(-away.x, 0.0, -away.z);
	}

	/**
	 * True when the rail at {@code pos} can take a connection on its side {@code side}: it has one there, or it has a
	 * free end, as in vanilla. A straight rail, such as a powered rail, takes it only in line with the end it keeps.
	 */
	public static boolean railCanMeet(ServerLevel level, SeamLayout layout, BlockPos pos, Direction side) {
		return railShapeMeeting(level, layout, pos, side) != null;
	}

	/** True when a rail in {@code state} has an end on its side {@code side}. */
	public static boolean railShapeEnds(BlockState state, Direction side) {
		return railEnds(railShape(state)).contains(side);
	}

	/** Turns the rail at {@code pos} to connect on its side {@code side}, when it can (see {@link #railCanMeet}). */
	public static void meetRail(ServerLevel level, SeamLayout layout, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		RailShape shape = railShapeMeeting(level, layout, pos, side);
		if (shape != null && shape != railShape(state)) {
			level.setBlockAndUpdate(pos, state.setValue(((BaseRailBlock) state.getBlock()).getShapeProperty(), shape));
		}
	}

	private static @Nullable RailShape railShapeMeeting(ServerLevel level, SeamLayout layout, BlockPos pos, Direction side) {
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof BaseRailBlock block)) {
			return null;
		}
		RailShape shape = railShape(state);
		List<Direction> ends = railEnds(shape);
		if (ends.contains(side)) {
			return shape;
		}
		List<Direction> joined = new ArrayList<>();
		for (Direction end : ends) {
			BlockPos next = pos.relative(end);
			for (BlockPos cell : List.of(next.above(), next, next.below())) {
				if (layout.insideWedge(cell.getX(), cell.getY(), cell.getZ()) && BaseRailBlock.isRail(level.getBlockState(cell))) {
					joined.add(end);
					break;
				}
			}
		}
		if (joined.size() >= 2) {
			return null;
		}
		Direction other = joined.isEmpty() ? side.getOpposite() : joined.get(0);
		if (other == side.getOpposite()) {
			return side.getAxis() == Direction.Axis.Z ? RailShape.NORTH_SOUTH : RailShape.EAST_WEST;
		}
		if (block.isStraight()) {
			return null;
		}
		boolean north = side == Direction.NORTH || other == Direction.NORTH;
		boolean east = side == Direction.EAST || other == Direction.EAST;
		return north ? (east ? RailShape.NORTH_EAST : RailShape.NORTH_WEST) : (east ? RailShape.SOUTH_EAST : RailShape.SOUTH_WEST);
	}

	/** The shape of a rail block. */
	public static RailShape railShape(BlockState rail) {
		return rail.getValue(((BaseRailBlock) rail.getBlock()).getShapeProperty());
	}

	/** The two sides of a rail of {@code shape} that it ends on. */
	private static List<Direction> railEnds(RailShape shape) {
		return switch (shape) {
			case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> List.of(Direction.NORTH, Direction.SOUTH);
			case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> List.of(Direction.EAST, Direction.WEST);
			case SOUTH_EAST -> List.of(Direction.SOUTH, Direction.EAST);
			case SOUTH_WEST -> List.of(Direction.SOUTH, Direction.WEST);
			case NORTH_WEST -> List.of(Direction.NORTH, Direction.WEST);
			case NORTH_EAST -> List.of(Direction.NORTH, Direction.EAST);
		};
	}
}

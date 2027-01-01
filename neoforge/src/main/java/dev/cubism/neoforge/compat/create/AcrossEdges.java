package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.createmod.catnip.levelWrappers.WrappedLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The machines of Create work in the frame of the face they stand on. A position past the wedge of that face stands for a
 * block of the next face, and these methods go from one to the other.
 */
public final class AcrossEdges {
	private AcrossEdges() {}

	/** The layout of a level of the world, or null. The scenes of Ponder and the levels of contraptions have the dimension of the world, but no cube. */
	public static @Nullable SeamLayout layout(@Nullable BlockGetter level) {
		return level instanceof Level world && !(level instanceof WrappedLevel) ? SeamLayout.of(world) : null;
	}

	/** Where the block of a position past the wedge is stored, or null within the wedge and while that chunk is not loaded. */
	public static @Nullable BlockPos owner(@Nullable BlockGetter level, BlockPos pos) {
		SeamLayout layout = layout(level);
		// Most lookups are far from an edge.
		if (layout == null || !layout.inRegion(pos.getX(), pos.getZ())
			|| layout.pastWedge(layout.faceIndexAt(pos.getX()), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 0.0) {
			return null;
		}
		BlockPos owner = SeamInteraction.loadedOwner((Level) level, layout, pos);
		return owner == pos ? null : owner;
	}

	/** The position to look for a block entity at: the owner across an edge, else {@code pos}. */
	public static BlockPos real(@Nullable BlockGetter level, BlockPos pos) {
		BlockPos owner = owner(level, pos);
		return owner == null ? pos : owner;
	}

	/** Where a block is stored, also while that chunk is not loaded. */
	public static BlockPos stored(@Nullable BlockGetter level, BlockPos pos) {
		SeamLayout layout = layout(level);
		return layout == null || !layout.inRegion(pos.getX(), pos.getZ()) ? pos : SeamInteraction.owner(layout, pos);
	}

	/** A place on the face that holds the block there. */
	public static Vec3 stored(@Nullable BlockGetter level, Vec3 pos) {
		return shown(level, pos, Vec3.atCenterOf(stored(level, BlockPos.containing(pos))));
	}

	/** The motion from the face of {@code from} to that of {@code to}, or null on one face. */
	public static int @Nullable [] motion(@Nullable BlockGetter level, Vec3i from, Vec3i to) {
		SeamLayout layout = layout(level);
		return layout == null ? null : SeamInteraction.regionMotion(layout, from.getX(), from.getZ(), to.getX(), to.getZ());
	}

	/** The motion from the face of one place to that of another, or null on one face. */
	public static int @Nullable [] motion(@Nullable BlockGetter level, Vec3 from, Vec3 to) {
		SeamLayout layout = layout(level);
		return layout == null ? null : SeamInteraction.regionMotion(layout, from.x, from.z, to.x, to.z);
	}

	/** Where a place shows on the face of {@code near}. */
	public static Vec3 shown(@Nullable BlockGetter level, Vec3 pos, Vec3 near) {
		int[] m = motion(level, pos, near);
		return m == null ? pos : SeamInteraction.move(m, pos);
	}

	/** Where a block shows on the face of {@code near}. */
	public static BlockPos shown(@Nullable BlockGetter level, BlockPos pos, BlockPos near) {
		SeamLayout layout = layout(level);
		BlockPos shown = layout == null || !layout.inRegion(near.getX(), near.getZ()) ? null : SeamInteraction.inRegionOf(layout, pos, near.getX());
		return shown == null ? pos : shown;
	}

	/** A direction on the face of {@code from}, as the face of {@code to} has it. */
	public static Direction turn(@Nullable BlockGetter level, Vec3i from, Vec3i to, Direction direction) {
		int[] m = motion(level, from, to);
		return m == null ? direction : SeamInteraction.rotate(m, direction);
	}

	/** A behaviour of a block across an edge, for a machine that names the sides in the frame of {@code pos}. */
	@SuppressWarnings("unchecked")
	public static <T extends BlockEntityBehaviour> @Nullable T behaviour(BlockGetter level, BlockPos pos, BlockPos owner, BehaviourType<T> type) {
		T behaviour = BlockEntityBehaviour.get(level, owner, type);
		int[] m = behaviour == null ? null : motion(level, pos, owner);
		if (m == null) {
			return behaviour;
		}
		if (behaviour instanceof DirectBeltInputBehaviour input) {
			return (T) new TurnedInput(input, m);
		}
		return behaviour instanceof TurnedPipe.Holder pipe ? (T) pipe.cubism$turned(layout(level).faceIndexAt(pos.getX()), m) : behaviour;
	}

	/**
	 * The machine that takes what a belt moves {@code way} onto {@code next}. The surfaces of two faces meet at a corner, so
	 * the end of a belt lies diagonally beside the first machine of the next face. An item goes around the corner to it when
	 * nothing is at {@code next}.
	 */
	public static @Nullable DirectBeltInputBehaviour inputAhead(Level level, BlockPos next, Direction way) {
		DirectBeltInputBehaviour input = BlockEntityBehaviour.get(level, next, DirectBeltInputBehaviour.TYPE);
		if (input != null || way.getAxis().isVertical() || !level.isLoaded(next)) {
			return input;
		}
		BlockPos around = next.below();
		BlockPos owner = owner(level, around);
		if (owner == null || owner(level, next.relative(way.getOpposite()).below()) != null) {
			return null;
		}
		BlockState between = level.getBlockState(real(level, next));
		input = between.getCollisionShape(level, next).isEmpty() ? BlockEntityBehaviour.get(level, owner, DirectBeltInputBehaviour.TYPE) : null;
		if (input == null) {
			return null;
		}
		// What moves out over the edge moves on away from it: the way there is the turned down.
		Direction on = turn(level, around, owner, Direction.DOWN);
		return on.getAxis().isVertical() ? null : new TurnedInput(input, side -> side == way ? on : turn(level, around, owner, side));
	}
}

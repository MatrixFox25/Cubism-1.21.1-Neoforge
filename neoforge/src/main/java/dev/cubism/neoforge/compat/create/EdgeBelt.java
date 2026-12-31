package dev.cubism.neoforge.compat.create;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.simpleRelays.AbstractSimpleShaftBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A belt that goes over an edge. It lies flat on both faces and turns in the cell on the diagonal between them. Every
 * segment is stored with the face that owns its cell and names its facing there, so the way along the belt is walked cell by
 * cell. Create counts on one direction for the whole belt instead.
 */
public final class EdgeBelt {
	/** How far the middle of an item on a belt is from the middle of the cell. */
	private static final double ITEM = 7.0 / 16.0;
	private static final double ARC = ITEM * Math.PI / 2.0;
	private static final VoxelShape[] BENDS = new VoxelShape[4];
	private static final VoxelShape[] LEGS = new VoxelShape[4];

	static {
		for (Direction inward : Direction.Plane.HORIZONTAL) {
			VoxelShape leg = arm(inward, 0.0, 3.0);
			LEGS[inward.get2DDataValue()] = leg;
			BENDS[inward.get2DDataValue()] = Shapes.or(leg, arm(inward, 3.0, 0.0));
		}
	}

	private EdgeBelt() {}

	/** A cell where it is stored, and the way there that a belt goes on. */
	public record Step(BlockPos pos, Direction way) {}

	/** The cells of a belt from its start, and which of them is on the diagonal. */
	public record Path(List<Step> cells, int corner) {
		public Step at(int segment) {
			return this.cells.get(Mth.clamp(segment, 0, this.cells.size() - 1));
		}

		/** The cell of a segment. One past an end is the next one in the frame of that end. */
		public BlockPos cell(int segment) {
			Step step = this.at(segment);
			return segment < 0 ? step.pos.relative(step.way.getOpposite()) : segment >= this.cells.size() ? step.pos.relative(step.way) : step.pos;
		}

		private boolean endsAtCorner() {
			return this.corner == 0 || this.corner == this.cells.size() - 1;
		}
	}

	private static VoxelShape arm(Direction inward, double bottom, double inner) {
		double top = 13.0;
		double[] x = across(inward.getStepX(), inner);
		double[] z = across(inward.getStepZ(), inner);
		return Block.box(x[0], bottom, z[0], x[1], top, z[1]);
	}

	private static double[] across(int inward, double inner) {
		return inward == 0 ? new double[] {1.0, 15.0} : inward > 0 ? new double[] {3.0, 16.0 - inner} : new double[] {inner, 13.0};
	}

	public static boolean flat(BlockState state) {
		return AllBlocks.BELT.has(state) && state.getValue(BeltBlock.SLOPE) == BeltSlope.HORIZONTAL;
	}

	private static double past(SeamLayout layout, BlockPos pos) {
		return layout.pastWedge(layout.faceIndexAt(pos.getX()), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
	}

	/** True for a cell on the diagonal that the way {@code out} leaves over the edge. */
	private static boolean leaves(SeamLayout layout, BlockPos pos, Direction out) {
		return layout.inRegion(pos.getX(), pos.getZ()) && Math.abs(past(layout, pos)) < 0.25 && past(layout, pos.relative(out)) > 0.25;
	}

	/** The next cell of a flat belt from {@code pos} on the horizontal way {@code way}. */
	public static Step next(BlockGetter level, BlockPos pos, Direction way) {
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout == null || !layout.inRegion(pos.getX(), pos.getZ())) {
			return new Step(pos.relative(way), way);
		}
		BlockPos shown = leaves(layout, pos, way) ? pos.below() : pos.relative(way);
		// A chunk that is not loaded must not make another cell of this one, so this does not ask for it.
		BlockPos owner = SeamInteraction.owner(layout, shown);
		int[] m = SeamInteraction.regionMotion(layout, pos.getX(), pos.getZ(), owner.getX(), owner.getZ());
		// What moves out over the edge moves on down in the frame of the face that it leaves.
		return new Step(owner, m == null ? way : SeamInteraction.rotate(m, Direction.DOWN));
	}

	/** The facing of a segment on the face of {@code from}, as the same belt has it on the face of {@code to}. */
	public static Direction facing(BlockGetter level, BlockPos from, Direction facing, BlockPos to) {
		int[] m = AcrossEdges.motion(level, from, to);
		if (m == null) {
			return facing;
		}
		Direction onward = SeamInteraction.rotate(m, Direction.DOWN);
		return SeamInteraction.rotate(m, facing) == Direction.UP ? onward : onward.getOpposite();
	}

	public static BlockState turned(BlockGetter level, BlockPos from, BlockState belt, BlockPos to) {
		return flat(belt) ? belt.setValue(BeltBlock.HORIZONTAL_FACING, facing(level, from, belt.getValue(BeltBlock.HORIZONTAL_FACING), to)) : belt;
	}

	/** The side of a cell on the diagonal that looks to the middle of its face when a belt turns there, else null. */
	public static @Nullable Direction bend(BlockGetter level, BlockPos pos, BlockState belt) {
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout == null || !flat(belt)) {
			return null;
		}
		Direction facing = belt.getValue(BeltBlock.HORIZONTAL_FACING);
		BeltPart part = belt.getValue(BeltBlock.PART);
		if (part != BeltPart.END && leaves(layout, pos, facing)) {
			return facing.getOpposite();
		}
		return part != BeltPart.START && leaves(layout, pos, facing.getOpposite()) ? facing : null;
	}

	public static @Nullable VoxelShape shape(BlockGetter level, BlockPos pos, BlockState belt) {
		Direction inward = bend(level, pos, belt);
		if (inward == null) {
			return null;
		}
		BeltPart part = belt.getValue(BeltBlock.PART);
		return (part == BeltPart.START || part == BeltPart.END ? LEGS : BENDS)[inward.get2DDataValue()];
	}

	/** The cells of a belt that goes over an edge, else null. */
	public static @Nullable Path path(BeltBlockEntity controller) {
		return ((Holder) controller).cubism$path();
	}

	/** Walks the cells once for each length of a belt. */
	public static @Nullable Path walk(BeltBlockEntity controller) {
		Level level = controller.getLevel();
		SeamLayout layout = AcrossEdges.layout(level);
		BlockPos pos = controller.getBlockPos();
		if (layout == null || controller.beltLength < 2 || !flat(controller.getBlockState()) || !layout.inRegion(pos.getX(), pos.getZ())
			|| past(layout, pos) < -controller.beltLength - 1.0) {
			return null;
		}
		List<Step> cells = new ArrayList<>();
		Step step = new Step(pos, controller.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING));
		int corner = -1;
		boolean over = false;
		for (int i = 0; i < controller.beltLength; i++) {
			cells.add(step);
			over |= AcrossEdges.motion(level, pos, step.pos) != null;
			if (i < controller.beltLength - 1 && leaves(layout, step.pos, step.way) || i > 0 && leaves(layout, step.pos, step.way.getOpposite())) {
				corner = i;
			}
			step = next(level, step.pos, step.way);
		}
		return over && corner >= 0 ? new Path(cells, corner) : null;
	}

	/** Gives the segment of a belt that names directions on its own face, for a place in cells from the start. */
	public static BeltBlockEntity segment(BeltBlockEntity controller, int segment) {
		Path path = path(controller);
		return path != null && controller.getLevel().getBlockEntity(path.at(segment).pos) instanceof BeltBlockEntity belt ? belt : controller;
	}

	/** The end that the items of a belt move to. */
	public static BeltBlockEntity end(BeltBlockEntity controller) {
		return path(controller) == null ? controller : segment(controller, controller.getDirectionAwareBeltMovementSpeed() > 0.0F ? controller.beltLength - 1 : 0);
	}

	/** Where a place on a belt is, on the face that stores its cell. */
	public static Vec3 place(Path path, float offset) {
		int segment = Mth.clamp(Mth.floor(offset), 0, path.cells.size() - 1);
		Step step = path.at(segment);
		double on = offset - segment - 0.5;
		Vec3 way = Vec3.atLowerCornerOf(step.way.getNormal());
		if (segment == path.corner) {
			// Cells side by side in storage are on one face. The other half of the corner goes down to the next one.
			boolean in = segment > 0 && path.at(segment - 1).pos.distManhattan(step.pos) != 1;
			boolean out = segment < path.cells.size() - 1 && path.at(segment + 1).pos.distManhattan(step.pos) != 1;
			if (in && (on < 0.0 || path.endsAtCorner())) {
				way = new Vec3(0.0, 1.0, 0.0);
			} else if (out && (on > 0.0 || path.endsAtCorner())) {
				way = new Vec3(0.0, -1.0, 0.0);
			}
		}
		return Vec3.atCenterOf(step.pos).add(way.scale(on));
	}

	/** Where an item is that would be at {@code offset} on a straight belt: along, up from the middle of the cells, and how far it turned over. */
	public record Lying(double along, double up, double angle) {}

	/** The item takes the way around the corner in the time that it takes for the other cells. */
	public static Lying lying(Path path, double offset) {
		int corner = path.corner;
		if (corner == path.cells.size() - 1) {
			return new Lying(offset, ITEM, 0.0);
		}
		if (corner == 0) {
			return new Lying(0.5 + ITEM, 0.5 - offset, Math.PI / 2.0);
		}
		double on = Mth.clamp(offset - corner, 0.0, 1.0) * (1.0 + ARC);
		double angle = Mth.clamp((on - 0.5) / ITEM, 0.0, Math.PI / 2.0);
		double straight = Math.min(on, 0.5) + Math.min(offset - corner, 0.0);
		double down = Math.max(on - 0.5 - ARC, 0.0) + Math.max(offset - corner - 1.0, 0.0);
		return new Lying(corner + straight + ITEM * Math.sin(angle), ITEM * Math.cos(angle) - down, angle);
	}

	/** The cells of a belt between two shafts on two faces, the first as start, or null where none fits. */
	public static @Nullable List<Step> between(Level level, BlockPos first, BlockPos second) {
		SeamLayout layout = AcrossEdges.layout(level);
		int[] m = AcrossEdges.motion(level, first, second);
		if (layout == null || m == null || !level.isLoaded(first) || !level.isLoaded(second)
			|| !ShaftBlock.isShaft(level.getBlockState(first)) || !ShaftBlock.isShaft(level.getBlockState(second))) {
			return null;
		}
		Direction.Axis axis = level.getBlockState(first).getValue(BlockStateProperties.AXIS);
		if (axis.isVertical() || turn(level, first, axis, second) != level.getBlockState(second).getValue(BlockStateProperties.AXIS)
			|| !(level.getBlockEntity(first) instanceof KineticBlockEntity from) || !(level.getBlockEntity(second) instanceof KineticBlockEntity to)) {
			return null;
		}
		float sense = SeamInteraction.rotate(m, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxisDirection().getStep();
		if (from.getTheoreticalSpeed() * sense * to.getTheoreticalSpeed() < 0.0F) {
			return null;
		}
		for (Direction way : Direction.Plane.HORIZONTAL) {
			if (way.getAxis() == axis) {
				continue;
			}
			List<Step> cells = new ArrayList<>();
			Step step = new Step(first, way);
			while (cells.size() < BeltConnectorItem.maxLength() && (AcrossEdges.motion(level, first, step.pos) == null || AcrossEdges.motion(level, second, step.pos) == null)) {
				cells.add(step);
				if (step.pos.equals(second)) {
					return cells;
				}
				BlockState state = level.getBlockState(step.pos);
				boolean shaft = ShaftBlock.isShaft(state) && state.getValue(AbstractSimpleShaftBlock.AXIS) == turn(level, first, axis, step.pos);
				if (!shaft && !state.canBeReplaced()) {
					break;
				}
				step = next(level, step.pos, step.way);
				if (!level.isLoaded(step.pos)) {
					break;
				}
			}
		}
		return null;
	}

	private static Direction.Axis turn(Level level, BlockPos from, Direction.Axis axis, BlockPos to) {
		return AcrossEdges.turn(level, from, to, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxis();
	}

	public static void create(Level level, List<Step> cells) {
		level.playSound(null, cells.get(cells.size() / 2).pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.5F, 1.0F);
		for (int i = 0; i < cells.size(); i++) {
			BlockPos pos = cells.get(i).pos;
			BlockState there = level.getBlockState(pos);
			BeltPart part = i == 0 ? BeltPart.START : i == cells.size() - 1 ? BeltPart.END : ShaftBlock.isShaft(there) ? BeltPart.PULLEY : BeltPart.MIDDLE;
			if (!there.canBeReplaced()) {
				level.destroyBlock(pos, false);
			}
			KineticBlockEntity.switchToBlockState(level, pos, ProperWaterloggedBlock.withWater(level, AllBlocks.BELT.getDefaultState()
				.setValue(BeltBlock.SLOPE, BeltSlope.HORIZONTAL).setValue(BeltBlock.PART, part).setValue(BeltBlock.HORIZONTAL_FACING, cells.get(i).way), pos));
		}
	}

	/** Kept by the controller of a belt, as an item asks for it several times in a tick. */
	public interface Holder {
		@Nullable Path cubism$path();
	}
}

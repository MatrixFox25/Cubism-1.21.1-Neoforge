package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Shafts and cogwheels turn each other across an edge. Create stores the place that the rotation comes from, so the
 * neighbors are named by where they are stored. What meets them there is worked out in the frame of the first of the two.
 */
@Mixin(value = RotationPropagator.class, remap = false)
public abstract class RotationPropagatorMixin {
	@Shadow
	private static float getAxisModifier(KineticBlockEntity be, Direction direction) {
		throw new AssertionError();
	}

	@Shadow
	private static boolean isLargeToLargeGear(BlockState from, BlockState to, BlockPos diff) {
		throw new AssertionError();
	}

	@Shadow
	private static boolean isLargeToSmallCog(BlockState from, BlockState to, IRotate defTo, BlockPos diff) {
		throw new AssertionError();
	}

	@ModifyReturnValue(method = "getPotentialNeighbourLocations", at = @At("RETURN"))
	private static List<BlockPos> cubism$neighborsAcrossEdge(List<BlockPos> neighbors, KineticBlockEntity be) {
		neighbors.replaceAll(pos -> AcrossEdges.real(be.getLevel(), pos));
		return neighbors;
	}

	@WrapMethod(method = "getRotationSpeedModifier")
	private static float cubism$modifierAcrossEdge(KineticBlockEntity from, KineticBlockEntity to, Operation<Float> original) {
		Level level = from.getLevel();
		int[] there = AcrossEdges.motion(level, from.getBlockPos(), to.getBlockPos());
		if (there == null) {
			return original.call(from, to);
		}
		BlockState stateFrom = from.getBlockState();
		BlockState stateTo = to.getBlockState();
		if (!(stateFrom.getBlock() instanceof IRotate rotateFrom) || !(stateTo.getBlock() instanceof IRotate rotateTo)) {
			return 0.0F;
		}
		BlockPos diff = AcrossEdges.shown(level, to.getBlockPos(), from.getBlockPos()).subtract(from.getBlockPos());
		boolean beside = diff.distManhattan(BlockPos.ZERO) == 1;
		// Belts and chain conveyors pass their speed on themselves. A conveyor names it about the up of its face.
		boolean chain = from instanceof ChainConveyorBlockEntity;
		float custom = chain || from instanceof BeltBlockEntity ? from.propagateRotationTo(to, stateFrom, stateTo, diff, false, false) : 0.0F;
		if (custom != 0.0F) {
			return chain ? custom : custom * cubism$sense(there, rotateFrom.getRotationAxis(stateFrom));
		}
		if (beside) {
			Direction direction = Direction.getNearest(diff.getX(), diff.getY(), diff.getZ());
			Direction back = SeamInteraction.rotate(there, direction.getOpposite());
			if (rotateFrom.hasShaftTowards(level, from.getBlockPos(), stateFrom, direction) && rotateTo.hasShaftTowards(level, to.getBlockPos(), stateTo, back)) {
				float modifier = getAxisModifier(to, back);
				return modifier == 0.0F ? 0.0F : getAxisModifier(from, direction) / modifier * cubism$sense(there, direction.getAxis());
			}
		}
		// A cogwheel can lie along any axis, so it always turns into the frame of the other. What cannot turn is air here.
		SeamLayout layout = AcrossEdges.layout(level);
		BlockState turned = SeamStates.turn(layout, stateTo, layout.faceIndexAt(to.getBlockPos().getX()), layout.faceIndexAt(from.getBlockPos().getX()));
		if (!(turned.getBlock() instanceof IRotate rotateTurned)) {
			return 0.0F;
		}
		Direction.Axis axis = rotateTurned.getRotationAxis(turned);
		float sense = cubism$sense(there, axis);
		if (isLargeToLargeGear(stateFrom, turned, diff)) {
			int along = rotateFrom.getRotationAxis(stateFrom).choose(diff.getX(), diff.getY(), diff.getZ());
			return along > 0 ^ axis.choose(diff.getX(), diff.getY(), diff.getZ()) > 0 ? -sense : sense;
		}
		if (ICogWheel.isLargeCog(stateFrom) && ICogWheel.isSmallCog(turned)) {
			return isLargeToSmallCog(stateFrom, turned, rotateTurned, diff) ? -2.0F * sense : 0.0F;
		}
		if (ICogWheel.isSmallCog(stateFrom) && ICogWheel.isLargeCog(turned)) {
			return isLargeToSmallCog(turned, stateFrom, rotateFrom, diff) ? -0.5F * sense : 0.0F;
		}
		return beside && ICogWheel.isSmallCog(stateFrom) && ICogWheel.isSmallCog(turned) && axis == rotateFrom.getRotationAxis(stateFrom)
			&& axis.choose(diff.getX(), diff.getY(), diff.getZ()) == 0 ? -sense : 0.0F;
	}

	/** A speed is about the positive way of an axis, and that way can turn into the negative way of an axis of the next face. */
	@Unique
	private static float cubism$sense(int[] motion, Direction.Axis axis) {
		return SeamInteraction.rotate(motion, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxisDirection().getStep();
	}
}

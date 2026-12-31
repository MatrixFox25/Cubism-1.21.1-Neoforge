package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.function.UnaryOperator;

/** A depot, belt or other machine of the next face, as one that names the sides in the frame of its own face sees it. */
public final class TurnedInput extends DirectBeltInputBehaviour {
	private final DirectBeltInputBehaviour real;
	private final UnaryOperator<Direction> turn;

	TurnedInput(DirectBeltInputBehaviour real, UnaryOperator<Direction> turn) {
		super(real.blockEntity);
		this.real = real;
		this.turn = turn;
	}

	TurnedInput(DirectBeltInputBehaviour real, int[] motion) {
		this(real, side -> SeamInteraction.rotate(motion, side));
	}

	@Override
	public boolean canInsertFromSide(Direction side) {
		return this.real.canInsertFromSide(this.turn.apply(side));
	}

	@Override
	public boolean isOccupied(Direction side) {
		return this.real.isOccupied(this.turn.apply(side));
	}

	@Override
	public ItemStack handleInsertion(TransportedItemStack stack, Direction side, boolean simulate) {
		return this.real.handleInsertion(stack, this.turn.apply(side), simulate);
	}

	@Override
	public @Nullable ItemStack tryExportingToBeltFunnel(ItemStack stack, @Nullable Direction side, boolean simulate) {
		return this.real.tryExportingToBeltFunnel(stack, side == null ? null : this.turn.apply(side), simulate);
	}

	@Override
	public boolean canSupportBeltFunnels() {
		// A funnel on a belt stands upright on the face of the belt.
		return false;
	}
}

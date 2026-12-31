package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeConnection;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/**
 * A pipe of the next face, as the pipes and pumps of another face see it. Create follows a line of pipes by position and
 * side from the pipe it starts at, so with this a line goes on over an edge in the frame of its start.
 */
public final class TurnedPipe extends FluidTransportBehaviour {
	/** A pipe keeps its turned views, as Create holds on to the pipes it found with weak references. */
	public interface Holder {
		TurnedPipe cubism$turned(int face, int[] motion);
	}

	private final FluidTransportBehaviour real;
	private final int[] motion;

	public TurnedPipe(FluidTransportBehaviour real, int[] motion) {
		super(real.blockEntity);
		this.real = real;
		this.motion = motion;
	}

	private Direction turn(Direction side) {
		return SeamInteraction.rotate(this.motion, side);
	}

	@Override
	public boolean canPullFluidFrom(FluidStack fluid, BlockState state, Direction direction) {
		return this.real.canPullFluidFrom(fluid, this.real.blockEntity.getBlockState(), this.turn(direction));
	}

	@Override
	public boolean canHaveFlowToward(BlockState state, Direction direction) {
		// The given state can be the air that stands for a pipe that cannot turn, so the pipe reads its own.
		return this.real.canHaveFlowToward(this.real.blockEntity.getBlockState(), this.turn(direction));
	}

	@Override
	public FluidStack getProvidedOutwardFluid(Direction side) {
		return this.real.getProvidedOutwardFluid(this.turn(side));
	}

	@Override
	public @Nullable PipeConnection getConnection(Direction side) {
		return this.real.getConnection(this.turn(side));
	}

	@Override
	public boolean hasAnyPressure() {
		return this.real.hasAnyPressure();
	}

	@Override
	public PipeConnection.@Nullable Flow getFlow(Direction side) {
		return this.real.getFlow(this.turn(side));
	}

	@Override
	public void addPressure(Direction side, boolean inbound, float pressure) {
		this.real.addPressure(this.turn(side), inbound, pressure);
	}

	@Override
	public void wipePressure() {
		this.real.wipePressure();
	}
}

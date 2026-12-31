package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.TurnedPipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(FluidTransportBehaviour.class)
public abstract class FluidTransportBehaviourMixin implements TurnedPipe.Holder {
	@Unique
	private TurnedPipe[] cubism$views;

	@Override
	public TurnedPipe cubism$turned(int face, int[] motion) {
		if (this.cubism$views == null) {
			this.cubism$views = new TurnedPipe[SeamLayout.FACES.length];
		}
		TurnedPipe view = this.cubism$views[face];
		if (view == null) {
			view = new TurnedPipe((FluidTransportBehaviour) (Object) this, motion);
			this.cubism$views[face] = view;
		}
		return view;
	}
}

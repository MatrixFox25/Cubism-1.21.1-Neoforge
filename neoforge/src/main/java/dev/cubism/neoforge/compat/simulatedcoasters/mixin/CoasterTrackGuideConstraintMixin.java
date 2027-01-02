package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import dev.cubism.compat.sable.ShipCrossing;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "dev.silvergold.simulatedcoasters.track.cart.CoasterTrackGuideConstraint", remap = false)
public abstract class CoasterTrackGuideConstraintMixin {
	@Shadow @Final private static Map<ServerSubLevel, ?> STATES;

	@Shadow
	static void remove(ServerSubLevel sub) {
		throw new AssertionError();
	}

	/** A cart is tied to the place on the track where it is. In each step the mod looks for that place again, so the cart can cross without the tie. */
	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void cubism$letCross(CallbackInfo ci) {
		ShipCrossing.GUIDES.add(new ShipCrossing.Guide() {
			@Override
			public boolean holds(ServerSubLevel ship) {
				return STATES.containsKey(ship);
			}

			@Override
			public void release(ServerSubLevel ship) {
				remove(ship);
			}
		});
	}
}

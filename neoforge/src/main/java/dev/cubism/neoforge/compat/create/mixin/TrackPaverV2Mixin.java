package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.roller.TrackPaverV2;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TrackPaverV2.class)
public abstract class TrackPaverV2Mixin {
	/** The rollers of a train pave column by column too. */
	@Inject(method = "paveCurve", at = @At("HEAD"), cancellable = true)
	private static void cubism$noColumnsOverEdge(CallbackInfo ci, @Local(argsOnly = true) BezierConnection curve) {
		if (EdgeCurve.motion(curve) != null) {
			ci.cancel();
		}
	}
}

package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.core.placement.TubePlacement;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A curve over an edge is measured on the cube. */
@Mixin(value = TubePlacement.class, remap = false)
public abstract class TubePlacementMixin {
	@WrapOperation(method = "handleHypertubeClicked", at = @At(value = "NEW", target = "(Lcom/pedrorok/hypertube/core/connection/SimpleConnection;Lcom/pedrorok/hypertube/core/connection/SimpleConnection;)Lcom/pedrorok/hypertube/core/connection/BezierConnection;"))
	private static BezierConnection cubism$overEdge(SimpleConnection from, SimpleConnection to, Operation<BezierConnection> original, @Local(argsOnly = true) Level level) {
		return original.call(from, EdgeTubes.shown(level, from, to));
	}

	@WrapOperation(method = "handleHypertubeClicked", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;of(Lcom/pedrorok/hypertube/core/connection/SimpleConnection;Lcom/pedrorok/hypertube/core/connection/SimpleConnection;)Lcom/pedrorok/hypertube/core/connection/BezierConnection;"))
	private static BezierConnection cubism$otherWayOverEdge(SimpleConnection from, SimpleConnection to, Operation<BezierConnection> original, @Local(argsOnly = true) Level level) {
		return original.call(from, EdgeTubes.shown(level, from, to));
	}
}

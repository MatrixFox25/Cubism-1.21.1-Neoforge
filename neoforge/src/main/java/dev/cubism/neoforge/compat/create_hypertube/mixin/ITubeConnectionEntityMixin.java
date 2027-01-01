package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.core.connection.interfaces.ITubeConnectionEntity;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A tube that breaks lets go of the one over the edge. */
@Mixin(value = ITubeConnectionEntity.class, remap = false)
public interface ITubeConnectionEntityMixin {
	@WrapOperation(method = "blockBroken(Lnet/minecraft/world/level/Level;Lcom/pedrorok/hypertube/core/connection/interfaces/IConnection;Lnet/minecraft/core/BlockPos;)I", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;getToPos()Lcom/pedrorok/hypertube/core/connection/SimpleConnection;"))
	private SimpleConnection cubism$endOnOwnFace(BezierConnection curve, Operation<SimpleConnection> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.end(level, curve);
	}
}

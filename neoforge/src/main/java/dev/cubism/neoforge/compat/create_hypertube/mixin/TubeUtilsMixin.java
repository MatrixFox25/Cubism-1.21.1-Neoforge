package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.utils.TubeUtils;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TubeUtils.class, remap = false)
public abstract class TubeUtilsMixin {
	@WrapOperation(method = "checkPlayerPlacingBlock", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;of(Lcom/pedrorok/hypertube/core/connection/SimpleConnection;Lcom/pedrorok/hypertube/core/connection/SimpleConnection;)Lcom/pedrorok/hypertube/core/connection/BezierConnection;"))
	private static BezierConnection cubism$overEdge(SimpleConnection from, SimpleConnection to, Operation<BezierConnection> original, @Local(argsOnly = true) Level level) {
		return original.call(from, EdgeTubes.shown(level, from, to));
	}

	@WrapOperation(method = "checkBlockCollision", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/collision/TubeCollision;occupied(Ljava/util/List;)Ljava/util/List;"))
	private static List<BlockPos> cubism$blocksOverEdge(List<Vec3> points, Operation<List<BlockPos>> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.owners(level, original.call(points));
	}
}

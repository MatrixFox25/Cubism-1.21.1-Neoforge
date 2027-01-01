package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.collision.TubeFiller;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The blocks that make a curve solid stand on both faces, each with its part of the shape turned to its face. */
@Mixin(value = TubeFiller.class, remap = false)
public abstract class TubeFillerMixin {
	@WrapOperation(method = {"place", "remove", "ownerBezier"}, at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/collision/TubeCollision;occupiedVolume(Ljava/util/List;)Ljava/util/List;"))
	private static List<BlockPos> cubism$blocksOverEdge(List<Vec3> points, Operation<List<BlockPos>> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.owners(level, original.call(points));
	}

	@WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/collision/TubeCollision;boxes(Ljava/util/List;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
	private static List<AABB> cubism$shapeOverEdge(List<Vec3> points, BlockPos pos, Operation<List<AABB>> original, @Local(argsOnly = true) Level level, @Local(ordinal = 0) BlockPos first) {
		int[] m = AcrossEdges.motion(level, first, pos);
		if (m == null) {
			return original.call(points, pos);
		}
		Vec3 middle = new Vec3(0.5, 0.5, 0.5);
		return original.call(points, AcrossEdges.shown(level, pos, first)).stream().map(box -> new AABB(
			SeamInteraction.rotate(m, box.getMinPosition().subtract(middle)).add(middle),
			SeamInteraction.rotate(m, box.getMaxPosition().subtract(middle)).add(middle))).toList();
	}

	@WrapOperation(method = "removeAll", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;getToPos()Lcom/pedrorok/hypertube/core/connection/SimpleConnection;"))
	private static SimpleConnection cubism$endOnOwnFace(BezierConnection curve, Operation<SimpleConnection> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.end(level, curve);
	}
}

package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pedrorok.hypertube.client.TubePathOutline;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TubePathOutline.class, remap = false)
public abstract class TubePathOutlineMixin {
	@WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;getBezierPoints(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Ljava/util/List;"))
	private static List<Vec3> cubism$asSeen(BezierConnection curve, Level level, BlockPos origin, Operation<List<Vec3>> original) {
		int[] m = AcrossEdges.motion(level, origin, Minecraft.getInstance().player.blockPosition());
		List<Vec3> points = original.call(curve, level, origin);
		return m == null ? points : points.stream().map(point -> SeamInteraction.move(m, point)).toList();
	}
}

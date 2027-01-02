package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.core.placement.TubePlacement;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TubePlacement.class, remap = false)
public abstract class TubePlacementMixin {
	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;of(Lcom/pedrorok/hypertube/core/connection/SimpleConnection;Lcom/pedrorok/hypertube/core/connection/SimpleConnection;)Lcom/pedrorok/hypertube/core/connection/BezierConnection;"))
	private static BezierConnection cubism$previewOverEdge(SimpleConnection from, SimpleConnection to, Operation<BezierConnection> original) {
		return original.call(from, EdgeTubes.shown(Minecraft.getInstance().level, from, to));
	}

	@WrapOperation(method = "drawCustomBlockSelection", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(DDD)V"))
	private static void cubism$firstOverEdge(PoseStack pose, double x, double y, double z, Operation<Void> original, @Local(argsOnly = true) Vec3 camera, @Local SimpleConnection first) {
		if (!EdgePose.to(pose, Minecraft.getInstance().level, camera, first.pos())) {
			original.call(pose, x, y, z);
		}
	}
}

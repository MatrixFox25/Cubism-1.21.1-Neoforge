package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.pedrorok.hypertube.utils.TubePulseEffect;
import com.pedrorok.hypertube.utils.TubePulseRenderer;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = TubePulseRenderer.class, remap = false)
public abstract class TubePulseRendererMixin {
	@WrapOperation(method = "renderEffect", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/utils/TubePulseRenderer;renderEffectAt(Lcom/pedrorok/hypertube/utils/TubePulseEffect;Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/phys/Vec3;F)V"))
	private static void cubism$asSeen(TubePulseEffect effect, PoseStack pose, VertexConsumer builder, Vec3 origin, float partialTicks, Operation<Void> original, @Local(argsOnly = true) Vec3 camera) {
		pose.pushPose();
		boolean turned = EdgePose.to(pose, Minecraft.getInstance().level, camera, effect.getOriginBlockPos());
		original.call(effect, pose, builder, turned ? Vec3.ZERO : origin, partialTicks);
		pose.popPose();
	}
}

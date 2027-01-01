package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.CogwheelChainInteractionHandler;
import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.CogwheelChainShape;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.UnaryOperator;

@Mixin(value = CogwheelChainInteractionHandler.class, remap = false)
public abstract class CogwheelChainInteractionHandlerMixin {
	@WrapOperation(method = "drawCustomBlockSelection", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/shape/CogwheelChainShape;drawOutline(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;Ljava/util/function/UnaryOperator;)V"))
	private static void cubism$outlineWhereSeen(CogwheelChainShape shape, PoseStack pose, VertexConsumer lines, UnaryOperator<Vec3> world, Operation<Void> original) {
		original.call(shape, pose, lines, (UnaryOperator<Vec3>) pos -> EdgePose.seen(world.apply(pos)));
	}
}

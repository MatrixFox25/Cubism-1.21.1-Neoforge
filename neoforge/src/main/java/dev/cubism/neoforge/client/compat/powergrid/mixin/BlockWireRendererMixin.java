package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(BlockWireRenderer.class)
public abstract class BlockWireRendererMixin {
	@ModifyArg(method = "render(Lorg/patryk3211/powergrid/electricity/wire/BlockWireEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", index = 2,
		at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireRenderer;renderSegment(Lcom/mojang/blaze3d/vertex/PoseStack;Lcom/mojang/blaze3d/vertex/VertexConsumer;IILnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction;FFI)V"))
	private int cubism$lightOfFace(int light, @Local(argsOnly = true) BlockWireEntity wire) {
		return FaceLightmaps.tag(light, wire.getX(), wire.getY(), wire.getZ());
	}
}

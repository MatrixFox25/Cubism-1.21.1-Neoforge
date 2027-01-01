package dev.cubism.neoforge.client.compat.tfmg.mixin;

import com.drmangotea.tfmg.base.TFMGUtils;
import com.drmangotea.tfmg.content.electricity.connection.cables.CablePos;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TFMGUtils.class)
public abstract class TFMGUtilsMixin {
	@Unique
	private static BlockPos cubism$drawn = BlockPos.ZERO;

	@Inject(method = "renderWire(Lnet/minecraft/world/level/Level;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lcom/drmangotea/tfmg/content/electricity/connection/cables/CablePos;Lcom/drmangotea/tfmg/content/electricity/connection/cables/CablePos;FFFFZ)V", at = @At("HEAD"))
	private static void cubism$rememberConnector(Level level, PoseStack pose, MultiBufferSource buffers, CablePos end, CablePos start, float curve, float r, float g, float b,
		boolean flippedLighting, CallbackInfo ci) {
		cubism$drawn = BlockPos.containing(start);
	}

	@WrapOperation(method = "addVertexPair", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
	private static int cubism$lightOfFace(int block, int sky, Operation<Integer> original) {
		return FaceLightmaps.tag(original.call(block, sky), cubism$drawn);
	}
}

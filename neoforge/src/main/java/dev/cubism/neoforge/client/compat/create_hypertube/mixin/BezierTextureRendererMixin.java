package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pedrorok.hypertube.client.BezierTextureRenderer;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = BezierTextureRenderer.class, remap = false)
public abstract class BezierTextureRendererMixin {
	@WrapOperation(method = "calculateRingLights", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private int cubism$lightOfFace(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		return FaceLightmaps.tag(original.call(level, pos), pos);
	}
}

package dev.cubism.neoforge.client.compat.create_new_age.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.core.BlockPos;
import org.antarcticgardens.cna.content.electricity.connector.Wire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Wire.class)
public abstract class WireMixin {
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
	private int cubism$lightOfFace(int block, int sky, Operation<Integer> original, @Local BlockPos pos) {
		return FaceLightmaps.tag(original.call(block, sky), pos);
	}
}

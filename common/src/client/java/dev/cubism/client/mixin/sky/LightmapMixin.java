package dev.cubism.client.mixin.sky;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.NativeImage;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each face of the cube has its own lightmap, see {@link FaceLightmaps}. */
@Mixin(LightTexture.class)
public abstract class LightmapMixin {
	@Shadow
	private boolean updateLightTexture;
	@Shadow
	@Final
	private NativeImage lightPixels;
	@Shadow
	@Final
	private Minecraft minecraft;

	@WrapMethod(method = "updateLightTexture")
	private void cubism$faces(float partialTicks, Operation<Void> original) {
		if (!this.updateLightTexture || !FaceLightmaps.update(this.minecraft.level, this.lightPixels, () -> {
			this.updateLightTexture = true;
			original.call(partialTicks);
		})) {
			original.call(partialTicks);
		}
	}

	@Inject(method = "turnOnLightLayer", at = @At("TAIL"))
	private void cubism$bindFaces(CallbackInfo ci) {
		FaceLightmaps.bind();
	}
}

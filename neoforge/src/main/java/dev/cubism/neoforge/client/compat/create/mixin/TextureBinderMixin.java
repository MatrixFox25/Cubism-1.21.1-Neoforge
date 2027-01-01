package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.engine_room.flywheel.backend.engine.TextureBinder;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The shaders of Flywheel read the lightmap as one map of 16 rows. In the stacked one of FaceLightmaps they hit the rows of
 * a face at night, and all machines were black. The own map of vanilla has the light at the camera, and Flywheel draws only
 * the face of the camera.
 */
@Mixin(TextureBinder.class)
public abstract class TextureBinderMixin {
	@WrapOperation(method = "bindLightAndOverlay", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getShaderTexture(I)I"))
	private static int cubism$oneLightmap(int unit, Operation<Integer> original) {
		return unit == 2 ? ((LightTextureAccessor) Minecraft.getInstance().gameRenderer.lightTexture()).cubism$lightTexture().getId() : original.call(unit);
	}
}

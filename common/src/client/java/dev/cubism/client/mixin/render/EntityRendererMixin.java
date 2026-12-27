package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** An entity is lit by the local time of its own face. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	@ModifyReturnValue(method = "getPackedLightCoords", at = @At("RETURN"))
	private int cubism$faceLight(int light, @Local(argsOnly = true) Entity entity) {
		return FaceLightmaps.tag(light, entity.getX(), entity.getY(), entity.getZ());
	}
}

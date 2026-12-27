package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.SeamClient;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Marks the entities that draw in the level: the inventory draws the player with the same renderer, always upright. */
@Mixin(LevelRenderer.class)
public abstract class LevelEntitiesMixin {
	@WrapMethod(method = "renderEntity")
	private void cubism$inLevel(Entity entity, double camX, double camY, double camZ, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, Operation<Void> original) {
		SeamClient.drawsLevel = true;
		try {
			original.call(entity, camX, camY, camZ, partialTicks, poseStack, buffers);
		} finally {
			SeamClient.drawsLevel = false;
		}
	}
}

package dev.cubism.neoforge.client.compat.create.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(OrientedContraptionEntity.class)
public abstract class CarriageBodyMixin {
	/** The body draws about the same point as it is placed about (see OrientedContraptionEntityMixin). */
	@Inject(method = "applyLocalTransforms", at = @At("HEAD"))
	private void cubism$drawOverEdge(PoseStack pose, float partialTicks, CallbackInfo ci) {
		Vec3 pivot = CubeTracks.pivot((OrientedContraptionEntity) (Object) this, partialTicks);
		pose.translate(pivot.x, pivot.y, pivot.z);
	}
}

package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.StationRenderer;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(StationRenderer.class)
public abstract class StationRendererMixin {
	/** The places for bogeys, while a station puts a train together on the next face. */
	@WrapOperation(method = "renderSafe(Lcom/simibubi/create/content/trains/station/StationBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
		at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
	private void cubism$assemblyOverEdge(PoseStack pose, float x, float y, float z, Operation<Void> original, StationBlockEntity station, float partialTicks, PoseStack stack, MultiBufferSource buffers, int light, int overlay) {
		if (!EdgePose.to(pose, station.getLevel(), Vec3.atLowerCornerOf(station.getBlockPos()), station.edgePoint.getGlobalPosition())) {
			original.call(pose, x, y, z);
		}
	}
}

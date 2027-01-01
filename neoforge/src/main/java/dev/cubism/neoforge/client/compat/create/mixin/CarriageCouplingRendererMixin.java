package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.CarriageCouplingRenderer;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The couplings of all trains draw in one go in the frame of the camera, also between two carriages on two faces. */
@Mixin(CarriageCouplingRenderer.class)
public abstract class CarriageCouplingRendererMixin {
	@WrapOperation(method = "renderAll", at = {
		@At(value = "INVOKE", target = "Lnet/createmod/catnip/data/Couple;getFirst()Ljava/lang/Object;"),
		@At(value = "INVOKE", target = "Lnet/createmod/catnip/data/Couple;getSecond()Ljava/lang/Object;")
	})
	private static Object cubism$whereItShows(Couple<?> anchors, Operation<Object> original, PoseStack pose, MultiBufferSource buffers, Vec3 camera) {
		return original.call(anchors) instanceof Vec3 anchor ? CubeTracks.shown(AcrossEdges.layout(Minecraft.getInstance().level), anchor, camera) : null;
	}
}

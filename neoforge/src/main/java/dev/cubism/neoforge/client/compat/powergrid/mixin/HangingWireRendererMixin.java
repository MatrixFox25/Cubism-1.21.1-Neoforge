package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.patryk3211.powergrid.electricity.wire.HangingWireRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HangingWireRenderer.class)
public abstract class HangingWireRendererMixin {
	/** A wire of another face is as far away as it shows. By the distance in storage it was always drawn coarse. */
	@WrapOperation(method = "render(Lorg/patryk3211/powergrid/electricity/wire/HangingWireEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;position()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$distanceWhereSeen(LocalPlayer player, Operation<Vec3> original, @Local(argsOnly = true) HangingWireEntity wire) {
		return AcrossEdges.shown(wire.level(), original.call(player), wire.position());
	}

	@WrapOperation(method = "lambda$render$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
	private static int cubism$lightOfFace(int block, int sky, Operation<Integer> original, @Local BlockPos pos) {
		return FaceLightmaps.tag(original.call(block, sky), pos);
	}
}

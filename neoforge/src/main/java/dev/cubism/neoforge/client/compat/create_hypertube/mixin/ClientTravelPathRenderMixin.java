package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.travel.client.ClientTravelPathRender;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ClientTravelPathRender.class, remap = false)
public abstract class ClientTravelPathRenderMixin {
	@WrapOperation(method = "handleClientPlayer", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;isInverted(Lnet/minecraft/core/BlockPos;)Z"))
	private static boolean cubism$endOverEdge(BezierConnection curve, BlockPos pos, Operation<Boolean> original) {
		return EdgeTubes.end(Minecraft.getInstance().level, curve).pos().equals(pos);
	}
}

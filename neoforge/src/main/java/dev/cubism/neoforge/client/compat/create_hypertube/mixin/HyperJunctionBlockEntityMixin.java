package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pedrorok.hypertube.blocks.blockentities.HyperJunctionBlockEntity;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Which end of a curve a junction is, when the curve comes to it over an edge. */
@Mixin(value = HyperJunctionBlockEntity.class, remap = false)
public abstract class HyperJunctionBlockEntityMixin {
	@WrapOperation(method = {"addToGoggleTooltip", "renderFromDirections"}, at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;isInverted(Lnet/minecraft/core/BlockPos;)Z"))
	private boolean cubism$endOverEdge(BezierConnection curve, BlockPos pos, Operation<Boolean> original) {
		return EdgeTubes.end(Minecraft.getInstance().level, curve).pos().equals(pos);
	}
}

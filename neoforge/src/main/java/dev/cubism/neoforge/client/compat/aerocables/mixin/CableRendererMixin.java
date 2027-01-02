package dev.cubism.neoforge.client.compat.aerocables.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tom.aerocables.client.CableRenderer;
import com.tom.aerocables.common.ICableConnector;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A cable is drawn in the frame of the connector where its rope starts. */
@Mixin(value = CableRenderer.class, remap = false)
public abstract class CableRendererMixin {
	@WrapOperation(method = "renderSplineToConnector", at = @At(value = "INVOKE", target = "Lcom/tom/aerocables/common/ICableConnector;getPosition()Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$endOverEdge(ICableConnector connector, Operation<BlockPos> original, @Local(argsOnly = true) BlockPos start) {
		return AcrossEdges.shown(Minecraft.getInstance().level, original.call(connector), start);
	}

	@WrapOperation(method = "renderSplineToConnector", at = @At(value = "INVOKE", target = "Lcom/tom/aerocables/common/ICableConnector;getFacing()Lnet/minecraft/core/Direction;"))
	private Direction cubism$facingOverEdge(ICableConnector connector, Operation<Direction> original, @Local(argsOnly = true) BlockPos start) {
		return AcrossEdges.turn(Minecraft.getInstance().level, connector.getPosition(), start, original.call(connector));
	}

	@WrapOperation(method = "renderSafe", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private int cubism$lightOverEdge(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		return FaceLightmaps.tag(original.call(level, stored), stored);
	}
}

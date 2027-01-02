package dev.cubism.neoforge.client.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.mrjulsen.wires.render.WireSegmentRenderData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The last piece in a section can end past the edge, where the light is that of the next face. */
@Mixin(value = WireSegmentRenderData.class, remap = false)
public abstract class WireSegmentRenderDataMixin {
	@WrapOperation(method = "getLight", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$lightOverEdge(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		return original.call(level, AcrossEdges.stored(Minecraft.getInstance().level, pos));
	}
}

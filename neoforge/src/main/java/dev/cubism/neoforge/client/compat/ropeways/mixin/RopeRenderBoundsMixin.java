package dev.cubism.neoforge.client.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.liukrast.ropeways.world.level.block.entity.RopeRenderBounds;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopeRenderBounds.class, remap = false)
public abstract class RopeRenderBoundsMixin {
	@WrapOperation(method = "of", at = @At(value = "NEW", target = "(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/AABB;"))
	private static AABB cubism$wheelOverEdge(BlockPos pos, Operation<AABB> original, @Local(argsOnly = true) BlockEntity wheel) {
		return original.call(AcrossEdges.shown(wheel.getLevel(), pos, wheel.getBlockPos()));
	}
}

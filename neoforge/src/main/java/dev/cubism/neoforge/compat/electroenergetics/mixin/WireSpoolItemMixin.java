package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.wire_spool.WireSpoolItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A wire over an edge is as long as it is on the cube. */
@Mixin(WireSpoolItem.class)
public abstract class WireSpoolItemMixin {
	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private double cubism$lengthAcrossEdge(BlockPos from, Vec3i to, Operation<Double> original, @Local(argsOnly = true) UseOnContext context) {
		return original.call(from, AcrossEdges.shown(context.getLevel(), new BlockPos(to), from));
	}

	@WrapOperation(method = "interactDetachedNode", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private double cubism$lengthToFreeNode(BlockPos from, Vec3i to, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return original.call(from, AcrossEdges.shown(level, new BlockPos(to), from));
	}
}

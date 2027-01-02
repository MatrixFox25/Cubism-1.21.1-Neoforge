package dev.cubism.neoforge.compat.createaddition.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mrh0.createaddition.energy.IWireNode;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(IWireNode.class)
public interface IWireNodeMixin {
	@WrapOperation(method = "connect", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private static double cubism$lengthAcrossEdge(BlockPos first, Vec3i second, Operation<Double> original, @Local(argsOnly = true) Level level) {
		return original.call(first, AcrossEdges.shown(level, (BlockPos) second, first));
	}
}

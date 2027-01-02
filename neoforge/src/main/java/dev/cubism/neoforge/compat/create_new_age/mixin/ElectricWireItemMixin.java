package dev.cubism.neoforge.compat.create_new_age.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.context.UseOnContext;
import org.antarcticgardens.cna.content.electricity.wire.ElectricWireItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ElectricWireItem.class)
public abstract class ElectricWireItemMixin {
	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private double cubism$lengthAcrossEdge(BlockPos clicked, Vec3i bound, Operation<Double> original, @Local(argsOnly = true) UseOnContext context) {
		return original.call(clicked, AcrossEdges.shown(context.getLevel(), (BlockPos) bound, clicked));
	}
}

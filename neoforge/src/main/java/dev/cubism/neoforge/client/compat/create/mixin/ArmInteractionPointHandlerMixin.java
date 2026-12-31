package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ArmInteractionPointHandler.class)
public abstract class ArmInteractionPointHandlerMixin {
	/** In storage a machine of the next face is far out of the range of the arm, and the handler dropped it. */
	@WrapOperation(method = "flushSettings", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private static boolean cubism$rangeOverEdge(BlockPos point, Vec3i arm, double range, Operation<Boolean> original) {
		return original.call(AcrossEdges.shown(Minecraft.getInstance().level, point, new BlockPos(arm)), arm, range);
	}
}

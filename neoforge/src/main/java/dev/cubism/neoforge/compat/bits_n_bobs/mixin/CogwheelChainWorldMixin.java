package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.world.CogwheelChainWorld;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CogwheelChainWorld.class, remap = false)
public abstract class CogwheelChainWorldMixin {
	@Shadow
	private Level getLevel() {
		throw new AssertionError();
	}

	@ModifyExpressionValue(method = "getChainDrivesAtPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$cogOverEdge(BlockPos pos) {
		return AcrossEdges.stored(this.getLevel(), pos);
	}
}

package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A new chain has all cogwheels as the face of the first one has them. */
@Mixin(value = PlacingCogwheelChain.class, remap = false)
public abstract class PlacingCogwheelChainMixin {
	@WrapOperation(method = "checkMissingNodesInLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$turnedCog(Level level, BlockPos pos, Operation<BlockState> original) {
		return EdgeCogs.state(level, pos, ((PlacingCogwheelChain) (Object) this).getFirstNode().pos());
	}
}

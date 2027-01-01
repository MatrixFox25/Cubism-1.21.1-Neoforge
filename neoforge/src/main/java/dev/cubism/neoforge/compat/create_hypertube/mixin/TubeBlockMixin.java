package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.blocks.TubeBlock;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A tube in a straight row goes on over an edge. */
@Mixin(value = TubeBlock.class, remap = false)
public abstract class TubeBlockMixin {
	@WrapOperation(method = "canTravelConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/LevelAccessor;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$tubeOverEdge(LevelAccessor level, BlockPos pos, Operation<BlockState> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	@WrapOperation(method = "canTravelConnect", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/blocks/TubeBlock;canOtherConnectTo(Lnet/minecraft/world/level/block/state/BlockState;Lcom/pedrorok/hypertube/blocks/TubeBlock;Lnet/minecraft/core/Direction;)Z"))
	private boolean cubism$sideOverEdge(TubeBlock self, BlockState state, TubeBlock tube, Direction side, Operation<Boolean> original, @Local(argsOnly = true) LevelAccessor level, @Local(ordinal = 1) BlockPos beside) {
		return original.call(self, state, tube, AcrossEdges.turn(level, beside, AcrossEdges.real(level, beside), side));
	}
}

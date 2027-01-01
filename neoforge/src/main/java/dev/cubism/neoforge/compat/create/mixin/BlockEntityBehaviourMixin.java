package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Belts, pipes, funnels and ejectors look for the machine next to them here. Past the wedge it is one of the next face. */
@Mixin(BlockEntityBehaviour.class)
public abstract class BlockEntityBehaviourMixin {
	@Inject(
		method = "get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;",
		at = @At("HEAD"), cancellable = true
	)
	private static <T extends BlockEntityBehaviour> void cubism$acrossEdge(BlockGetter level, BlockPos pos, BehaviourType<T> type, CallbackInfoReturnable<T> cir) {
		BlockPos owner = AcrossEdges.owner(level, pos);
		if (owner != null) {
			cir.setReturnValue(AcrossEdges.behaviour(level, pos, owner, type));
		}
	}
}

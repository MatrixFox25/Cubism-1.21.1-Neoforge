package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEdit;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlan;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A cogwheel that a player puts into a chain goes to the face of the first cogwheel of that chain. */
@Mixin(value = PartialEditCogwheelChainPacket.class, remap = false)
public abstract class PartialEditCogwheelChainPacketMixin {
	@WrapOperation(method = "handle", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlanner;plan(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEdit;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlan;"))
	private CogwheelChainPartialEditInsertionPlan cubism$planOverEdge(CogwheelChain chain, CogwheelChainPartialEdit edit, BlockPos pos, BlockState state, Operation<CogwheelChainPartialEditInsertionPlan> original, @Local Level level) {
		BlockPos first = edit.controllerPos();
		return original.call(chain, edit, AcrossEdges.shown(level, pos, first), EdgeCogs.turned(level, state, pos, first));
	}
}

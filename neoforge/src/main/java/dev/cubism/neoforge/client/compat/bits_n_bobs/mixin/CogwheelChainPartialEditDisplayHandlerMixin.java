package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEdit;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditDisplayHandler;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlan;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInteractionHandler;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The preview of a cogwheel that the player puts into a chain. */
@Mixin(value = CogwheelChainPartialEditDisplayHandler.class, remap = false)
public abstract class CogwheelChainPartialEditDisplayHandlerMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlanner;planWithCandidate(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEdit;Lnet/minecraft/core/BlockPos;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChainCandidate;)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/edit/CogwheelChainPartialEditInsertionPlan;"))
	private static CogwheelChainPartialEditInsertionPlan cubism$planOverEdge(CogwheelChain chain, CogwheelChainPartialEdit edit, BlockPos pos, CogwheelChainCandidate cog, Operation<CogwheelChainPartialEditInsertionPlan> original,
		@Local ClientLevel level, @Local CogwheelChainPartialEditInteractionHandler.ProposedPlacement placement) {
		BlockPos first = edit.controllerPos();
		CogwheelChainCandidate shown = AcrossEdges.motion(level, pos, first) == null ? cog : CogwheelChainCandidate.getForBlock(EdgeCogs.turned(level, placement.placementState(), pos, first));
		return shown == null ? null : original.call(chain, edit, AcrossEdges.shown(level, pos, first), shown);
	}

	/** The server puts the block at just this place, and a place past the edge holds no block. */
	@ModifyReturnValue(method = "resolveProposedPlacement", at = @At("RETURN"))
	private static CogwheelChainPartialEditInteractionHandler.ProposedPlacement cubism$notPastEdge(CogwheelChainPartialEditInteractionHandler.ProposedPlacement placement, @Local(argsOnly = true) ClientLevel level) {
		return placement == null || !AcrossEdges.stored(level, placement.pos()).equals(placement.pos()) ? null : placement;
	}
}

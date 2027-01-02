package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.CogwheelChainPlacementEffect;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.CogwheelChainPlacementInteraction;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The preview of a new chain, in the frame of its first cogwheel. */
@Mixin(value = CogwheelChainPlacementEffect.class, remap = false)
public abstract class CogwheelChainPlacementEffectMixin {
	@WrapOperation(method = "getTargetedBlockAndDisplay", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/placement/CogwheelChainPlacementEffect;displayTargetCandidate(Lnet/minecraft/client/multiplayer/ClientLevel;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/PlacingCogwheelNode;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChainCandidate;)Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$nextOverEdge(ClientLevel level, PlacingCogwheelNode last, BlockPos pos, BlockState state, CogwheelChainCandidate cog, Operation<BlockPos> original) {
		BlockPos first = cubism$first();
		BlockState turned = EdgeCogs.turned(level, state, pos, first);
		CogwheelChainCandidate shown = CogwheelChainCandidate.getForBlock(turned);
		return shown == null ? null : original.call(level, last, AcrossEdges.shown(level, pos, first), turned, shown);
	}

	@ModifyExpressionValue(method = "displayProjectedTarget", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/BlockHitResult;getLocation()Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$lookOverEdge(Vec3 pos, @Local(argsOnly = true) ClientLevel level) {
		return AcrossEdges.shown(level, pos, Vec3.atCenterOf(cubism$first()));
	}

	@Unique
	private static BlockPos cubism$first() {
		return CogwheelChainPlacementInteraction.getCurrentBuildingChain().getFirstNode().pos();
	}
}

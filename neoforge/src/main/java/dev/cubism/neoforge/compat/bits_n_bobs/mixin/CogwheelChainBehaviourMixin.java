package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.cake.azimuth.behaviour.SuperBlockEntityBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.ResidualChainResult;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The cogwheels of a chain find each other over an edge. */
@Mixin(value = CogwheelChainBehaviour.class, remap = false)
public abstract class CogwheelChainBehaviourMixin extends SuperBlockEntityBehaviour {
	@Shadow
	private Vec3i controllerOffset;

	private CogwheelChainBehaviourMixin(SmartBlockEntity be) {
		super(be);
	}

	@WrapOperation(method = {"checkIntegrity", "resolveControllerBehaviour", "getChainRotationFactor", "addExtraPropagationLocations", "addPropagationLocationsFromControllerExcept", "clearStoredChains", "tryReplaceWithResidualChain"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$cogOverEdge(BlockPos pos, Vec3i way, Operation<BlockPos> original) {
		return AcrossEdges.stored(this.getLevel(), original.call(pos, way));
	}

	@WrapOperation(method = "isInSameChain", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/Vec3i;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/Vec3i;"))
	private Vec3i cubism$firstOverEdge(Vec3i way, Vec3i pos, Operation<Vec3i> original) {
		return AcrossEdges.stored(this.getLevel(), new BlockPos(original.call(way, pos)));
	}

	@WrapOperation(method = "isInSameChain", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;subtract(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$wayToFirst(BlockPos first, Vec3i pos, Operation<BlockPos> original) {
		return original.call(AcrossEdges.shown(this.getLevel(), first, new BlockPos(pos)), pos);
	}

	/** The chain has its cogwheels as the face of the first one has them. */
	@ModifyArg(method = {"tryTransferOnRemoval", "lambda$getChainRotationFactor$2"}, at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;getNodeFromControllerOffset(Lnet/minecraft/core/Vec3i;)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/PathedCogwheelNode;"))
	private Vec3i cubism$wayOnFaceOfFirst(Vec3i way) {
		BlockPos first = this.controllerOffset == null ? this.getPos() : this.cubism$first();
		return AcrossEdges.motion(this.getLevel(), this.getPos(), first) == null ? way : first.subtract(AcrossEdges.shown(this.getLevel(), this.getPos(), first));
	}

	/** A speed is about the positive way of an axis, and that way can turn into the negative way of an axis of the next face. */
	@ModifyReturnValue(method = "getChainRotationFactor", at = @At("RETURN"))
	private float cubism$factorOnOwnFace(float factor) {
		if (this.controllerOffset == null || factor == 0.0F) {
			return factor;
		}
		Direction axis = Direction.fromAxisAndDirection(CogwheelChainCandidate.getAxis(this.getBlockState()), Direction.AxisDirection.POSITIVE);
		return factor * AcrossEdges.turn(this.getLevel(), this.getPos(), this.cubism$first(), axis).getAxisDirection().getStep();
	}

	@WrapOperation(method = "tryReplaceWithResidualChain", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/ResidualChainResult;tryBuildResidualChain(Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/CogwheelChain;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/graph/ResidualChainResult;"))
	private ResidualChainResult cubism$restOverEdge(CogwheelChain chain, BlockPos first, BlockPos removed, Operation<ResidualChainResult> original) {
		return original.call(chain, first, AcrossEdges.shown(this.getLevel(), removed, first));
	}

	@Unique
	private BlockPos cubism$first() {
		return AcrossEdges.stored(this.getLevel(), this.getPos().offset(this.controllerOffset));
	}
}

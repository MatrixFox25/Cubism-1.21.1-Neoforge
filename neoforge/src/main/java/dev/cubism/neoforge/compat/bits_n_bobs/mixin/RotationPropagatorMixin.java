package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;

/** Comes after the mixin for Create, which does not know these chains. */
@Mixin(value = RotationPropagator.class, priority = 1100, remap = false)
public abstract class RotationPropagatorMixin {
	@WrapMethod(method = "getRotationSpeedModifier")
	private static float cubism$chainOverEdge(KineticBlockEntity from, KineticBlockEntity to, Operation<Float> original) {
		float modifier = original.call(from, to);
		if (modifier != 0.0F || AcrossEdges.motion(from.getLevel(), from.getBlockPos(), to.getBlockPos()) == null) {
			return modifier;
		}
		CogwheelChainBehaviour chain = BlockEntityBehaviour.get(from, CogwheelChainBehaviour.TYPE);
		BlockPos diff = AcrossEdges.shown(from.getLevel(), to.getBlockPos(), from.getBlockPos()).subtract(from.getBlockPos());
		return chain == null ? 0.0F : chain.propagateRotationTo(to, from.getBlockState(), to.getBlockState(), diff, false, false);
	}
}

package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviourRenderer;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Position;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A chain near the camera has more detail, also one of another face. */
@Mixin(value = CogwheelChainBehaviourRenderer.class, remap = false)
public abstract class CogwheelChainBehaviourRendererMixin {
	@WrapOperation(method = "renderChain", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;closerThan(Lnet/minecraft/core/Position;D)Z"))
	private boolean cubism$nearOverEdge(Vec3 camera, Position chain, double distance, Operation<Boolean> original) {
		return original.call(AcrossEdges.shown(Minecraft.getInstance().level, camera, (Vec3) chain), chain, distance);
	}
}

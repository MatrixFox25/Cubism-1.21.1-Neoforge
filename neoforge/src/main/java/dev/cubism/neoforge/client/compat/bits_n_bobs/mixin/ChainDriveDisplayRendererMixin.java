package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.ChainDriveDisplayRenderer;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ChainDriveDisplayRenderer.class, remap = false)
public abstract class ChainDriveDisplayRendererMixin {
	@ModifyVariable(method = "renderBlockOutline(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/core/BlockPos;I)V", at = @At("HEAD"), argsOnly = true)
	private static BlockPos cubism$outlineWhereStored(BlockPos pos, @Local(argsOnly = true) ClientLevel level) {
		return AcrossEdges.stored(level, pos);
	}

	/** The two ends can be places of two faces. */
	@ModifyVariable(method = "renderParticlesBetween", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static Vec3 cubism$endOverEdge(Vec3 to, @Local(argsOnly = true) ClientLevel level, @Local(argsOnly = true, ordinal = 0) Vec3 from) {
		return AcrossEdges.shown(level, to, from);
	}

	@WrapOperation(method = "renderParticlesBetween", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;addParticle(Lnet/minecraft/core/particles/ParticleOptions;ZDDDDDD)V"))
	private static void cubism$particlesOverEdge(ClientLevel level, ParticleOptions particle, boolean always, double x, double y, double z, double dx, double dy, double dz, Operation<Void> original) {
		Vec3 pos = AcrossEdges.stored(level, new Vec3(x, y, z));
		original.call(level, particle, always, pos.x, pos.y, pos.z, dx, dy, dz);
	}
}

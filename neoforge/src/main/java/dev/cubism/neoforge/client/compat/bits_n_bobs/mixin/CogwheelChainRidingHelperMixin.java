package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachment;
import com.kipti.bnb.content.kinetics.cogwheel_chain.riding.CogwheelChainRidingHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.client.compat.create.RideLook;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A player who hangs on a chain crosses an edge by itself, as on foot. */
@Mixin(value = CogwheelChainRidingHelper.class, remap = false)
public abstract class CogwheelChainRidingHelperMixin {
	@Shadow
	private static int catchingUp;
	@Unique
	private static final RideLook cubism$FACE = new RideLook();

	/** The body turns at the edge and is then off the chain for some ticks, as at the start of a ride. */
	@Inject(method = "clientTick", at = @At("HEAD"))
	private static void cubism$catchUp(LocalPlayer player, CallbackInfo ci) {
		if (cubism$FACE.crossed() != null && CogwheelChainRidingHelper.isRiding()) {
			catchingUp = 20;
		}
	}

	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/attachment/CogwheelChainAttachment;getCurrentPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$chainOnFaceOfPlayer(CogwheelChainAttachment attachment, Level level, Operation<Vec3> original) {
		Vec3 pos = original.call(attachment, level);
		return pos.equals(Vec3.ZERO) ? pos : EdgePose.seen(pos);
	}
}

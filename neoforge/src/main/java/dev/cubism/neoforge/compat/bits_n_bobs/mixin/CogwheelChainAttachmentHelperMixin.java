package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachmentHelper;
import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.ChainCoordinateSpace;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeSpace;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CogwheelChainAttachmentHelper.class, remap = false)
public abstract class CogwheelChainAttachmentHelperMixin {
	@WrapOperation(method = "findNearestAttachment(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;D)Lcom/kipti/bnb/content/kinetics/cogwheel_chain/attachment/CogwheelChainAttachment;",
		at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/shape/ChainCoordinateSpace;toWorld(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$chainNearPlace(ChainCoordinateSpace space, Vec3 pos, Operation<Vec3> original, @Local(argsOnly = true) Vec3 place) {
		return ((EdgeSpace) space).cubism$near(original.call(space, pos), place);
	}
}

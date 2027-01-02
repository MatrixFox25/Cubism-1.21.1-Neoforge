package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.ChainCoordinateSpace;
import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.ChainDriveShapeHelper;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeSpace;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A look at a chain meets it where it shows on the face of the eye. */
@Mixin(value = ChainDriveShapeHelper.class, remap = false)
public abstract class ChainDriveShapeHelperMixin {
	@WrapOperation(method = "testRayHit", at = @At(value = "INVOKE", target = "Lcom/kipti/bnb/content/kinetics/cogwheel_chain/shape/ChainCoordinateSpace;toWorld(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$hitNearEye(ChainCoordinateSpace space, Vec3 pos, Operation<Vec3> original, @Local(argsOnly = true, ordinal = 0) Vec3 origin) {
		return ((EdgeSpace) space).cubism$near(original.call(space, pos), origin);
	}
}

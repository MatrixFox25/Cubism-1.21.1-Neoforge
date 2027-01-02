package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.CableCarPrinterBlockEntity;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows and prints each cabin on the face that the rope goes over there. */
@Mixin(value = CableCarPrinterBlockEntity.class, remap = false)
public abstract class CableCarPrinterBlockEntityMixin {
	@WrapOperation(method = {"copyBox", "buildPreview"}, at = {
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;heading(D)Lnet/minecraft/world/phys/Vec3;")})
	private Vec3 cubism$cabinOnFace(RopePath path, double s, Operation<Vec3> original) {
		return original.call(EdgeRopes.at(((BlockEntity) (Object) this).getLevel(), path, s), s);
	}
}

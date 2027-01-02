package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.CableCarPrinterBlockEntity;
import net.liukrast.ropeways.world.level.block.entity.CableObserverBlockEntity;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = {CableObserverBlockEntity.class, CableCarPrinterBlockEntity.class}, remap = false)
public abstract class CableObserverBlockEntityMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;closest(Lnet/minecraft/world/phys/Vec3;D)D"))
	private double cubism$ropeOnFace(RopePath path, Vec3 pos, double reach, Operation<Double> original) {
		return original.call(EdgeRopes.near(((BlockEntity) (Object) this).getLevel(), path, pos), pos, reach);
	}
}

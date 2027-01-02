package dev.cubism.neoforge.client.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.liukrast.ropeways.client.RopePlacementPreview;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopePlacementPreview.class, remap = false)
public abstract class RopePlacementPreviewMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/HitResult;getLocation()Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$aimOverEdge(HitResult hit, Operation<Vec3> original, @Local(ordinal = 0) BlockPos from) {
		return AcrossEdges.shown(Minecraft.getInstance().level, original.call(hit), Vec3.atCenterOf(from));
	}
}

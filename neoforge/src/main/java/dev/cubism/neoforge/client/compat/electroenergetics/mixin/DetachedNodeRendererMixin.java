package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.client.DetachedNodeRenderer;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(DetachedNodeRenderer.class)
public abstract class DetachedNodeRendererMixin {
	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/client/ClientNodeData;getPos(F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$whereSeen(Vec3 pos) {
		return pos == null ? null : EdgePose.seen(pos);
	}
}

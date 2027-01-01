package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.createmod.catnip.outliner.Outline;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClickToLinkBlockItem.class)
public abstract class ClickToLinkOutlineMixin {
	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/outliner/Outliner;showAABB(Ljava/lang/Object;Lnet/minecraft/world/phys/AABB;)Lnet/createmod/catnip/outliner/Outline$OutlineParams;"))
	private static Outline.OutlineParams cubism$boxWhereSeen(Outliner outliner, Object key, AABB box, Operation<Outline.OutlineParams> original) {
		return original.call(outliner, key, EdgePose.seen(box));
	}
}

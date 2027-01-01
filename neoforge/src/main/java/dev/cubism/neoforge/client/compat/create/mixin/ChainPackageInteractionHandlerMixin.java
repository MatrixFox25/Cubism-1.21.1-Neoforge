package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.kinetics.chainConveyor.ChainPackageInteractionHandler;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChainPackageInteractionHandler.class)
public abstract class ChainPackageInteractionHandlerMixin {
	@ModifyExpressionValue(method = "*", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorPackage$ChainConveyorPackagePhysicsData;targetPos:Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$packageWhereSeen(Vec3 pos) {
		return pos == null ? null : EdgePose.seen(pos);
	}
}

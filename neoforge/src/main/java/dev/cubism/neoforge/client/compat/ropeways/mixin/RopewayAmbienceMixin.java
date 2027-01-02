package dev.cubism.neoforge.client.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.liukrast.ropeways.client.RopewayAmbience;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopewayAmbience.class, remap = false)
public abstract class RopewayAmbienceMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$heardOverEdge(Player player, Vec3 wheel, Operation<Double> original) {
		return original.call(player, AcrossEdges.shown(player.level(), wheel, player.position()));
	}
}

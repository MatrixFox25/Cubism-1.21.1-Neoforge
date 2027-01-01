package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.simulation.RequestVoltageDataPacket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player may ask for the voltage of a node near them, also across an edge. */
@Mixin(RequestVoltageDataPacket.class)
public abstract class RequestVoltageDataPacketMixin {
	@WrapOperation(method = "handle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$nearAcrossEdge(Vec3 node, Vec3 player, Operation<Double> original, @Local(argsOnly = true) ServerPlayer asking) {
		return original.call(node, AcrossEdges.shown(asking.level(), player, node));
	}
}

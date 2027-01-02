package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket;
import com.kipti.bnb.network.packets.from_client.WrenchCogwheelChainPacket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The reach of a player to a chain goes over an edge. */
@Mixin(value = {PartialEditCogwheelChainPacket.class, WrenchCogwheelChainPacket.class}, remap = false)
public abstract class ChainPacketMixin {
	@WrapOperation(method = "handle", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(DDD)D"))
	private double cubism$reachOverEdge(ServerPlayer player, double x, double y, double z, Operation<Double> original) {
		Vec3 pos = AcrossEdges.shown(player.level(), new Vec3(x, y, z), player.position());
		return original.call(player, pos.x, pos.y, pos.z);
	}
}

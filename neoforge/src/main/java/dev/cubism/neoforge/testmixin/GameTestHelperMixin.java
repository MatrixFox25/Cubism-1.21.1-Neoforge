package dev.cubism.neoforge.testmixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** NeoForge refuses the packets of mods to a player without a client, and a mod that sends one to each player, such as Create, stopped the server. */
@Mixin(GameTestHelper.class)
public abstract class GameTestHelperMixin {
	@WrapOperation(method = "makeMockServerPlayerInLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;placeNewPlayer(Lnet/minecraft/network/Connection;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/network/CommonListenerCookie;)V"))
	private void cubism$clientWithAllMods(PlayerList players, Connection connection, ServerPlayer player, CommonListenerCookie cookie, Operation<Void> original) {
		NetworkRegistry.configureMockConnection(connection);
		original.call(players, connection, player, cookie);
	}
}

package dev.cubism.neoforge.client;

import dev.cubism.CubismMod;
import dev.cubism.client.CubismClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

/** The client keeps the layout that a server sent. A vanilla world must not get the cube of the world before it. */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class SeamClientEvents {
	private SeamClientEvents() {
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		CubismClient.onDisconnect();
	}

	@SubscribeEvent
	public static void onClone(ClientPlayerNetworkEvent.Clone event) {
		CubismClient.onLevelChange(event.getNewPlayer().clientLevel);
	}

	@SubscribeEvent
	public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
		CubismClient.onLevelChange(event.getPlayer().clientLevel);
	}

	@SubscribeEvent
	public static void onCommands(RegisterClientCommandsEvent event) {
		CubismClient.registerCommands(event.getDispatcher(), (source, line) -> source.sendSuccess(() -> line, false));
	}
}

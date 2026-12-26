package dev.cubism.neoforge.client;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

/** The client keeps the layout that a server sent. A vanilla world must not get the cube of the world before it. */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class SeamClientEvents {
	private SeamClientEvents() {
	}

	@SubscribeEvent
	public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		SeamLayout.setClient(null);
	}
}

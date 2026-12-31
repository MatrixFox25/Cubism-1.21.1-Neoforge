package dev.cubism.client.compat.sable;

import dev.cubism.compat.sable.Ships;
import net.minecraft.client.player.LocalPlayer;

/** What the rest of the client asks the integration of Sable. No type of Sable is here, so it loads without the mod. */
public final class ClientShips {
	private ClientShips() {}

	/** Shows all ships in the region that the player just moved to, or a frame would show them where they are not. */
	public static void follow(LocalPlayer player) {
		if (Ships.LOADED) {
			ShipView.follow(player);
		}
	}
}

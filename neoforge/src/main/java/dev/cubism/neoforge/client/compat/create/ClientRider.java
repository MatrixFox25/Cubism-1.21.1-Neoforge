package dev.cubism.neoforge.client.compat.create;

import dev.cubism.client.CubeFlight;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;

/** Apart from CarriageTurn, which the server loads too. */
public final class ClientRider {
	private ClientRider() {}

	public static void carriedAcross(Entity vehicle, int from, int to, double pivotY) {
		LocalPlayer player = Minecraft.getInstance().player;
		if (player != null && player.getRootVehicle() == vehicle) {
			CubeFlight.carriedAcross(player, from, to, pivotY);
		}
	}
}

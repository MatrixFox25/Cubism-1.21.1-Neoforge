package dev.cubism.neoforge.clienttest;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.TurnedFaces;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * Flies over an edge and back again and again. Logs the chunks that came and went around each crossing, and how long the
 * frames and the server ticks took there and away from it. For what a long frame does, see the load trace.
 */
final class CrossDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final int SETTLE = Integer.getInteger("cubism.clienttest.crossing.settle", 600);
	/** Ticks that the flight goes on after a crossing. The tracking of Immersive Portals drops a chunk after up to 65. */
	private static final int TURN = 80;
	private static final int CROSSINGS = 6;

	private static int ticks;
	private static int face = -1;
	private static int crossedAt = -1000;
	private static int crossings;
	private static boolean back;
	private static int loads;
	private static int unloads;
	private static long lastFrame;
	private static long tickStart;
	private static final List<Double> AWAY = new ArrayList<>();
	private static final List<Double> NEAR = new ArrayList<>();
	private static final List<Double> TICKS = new ArrayList<>();

	private CrossDriver() {
	}

	/** Each frame, from the render thread. */
	static void frame() {
		long now = System.nanoTime();
		if (lastFrame != 0 && ticks > SETTLE) {
			double ms = (now - lastFrame) / 1.0E6;
			(ticks - crossedAt < 15 ? NEAR : AWAY).add(ms);
		}
		lastFrame = now;
	}

	/** A chunk that the client got or dropped. A crossing that keeps the world loaded has few of them. */
	static void chunk(boolean load) {
		if (load) {
			loads++;
		} else {
			unloads++;
		}
	}

	static void serverTick(boolean start) {
		long now = System.nanoTime();
		if (start) {
			tickStart = now;
		} else if (tickStart != 0) {
			if (ticks > SETTLE) {
				synchronized (TICKS) {
					TICKS.add((now - tickStart) / 1.0E6);
				}
			}
			tickStart = 0;
		}
	}

	static void tick(Minecraft minecraft) {
		var player = minecraft.player;
		SeamLayout layout = SeamLayout.of(minecraft.level);
		ticks++;
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		double rim = layout.radius;
		double y = layout.centerY + layout.radius + 50;
		if (ticks == 1) {
			minecraft.options.hideGui = true;
			// Software rendering of a large picture takes longer than the stutter.
			minecraft.getWindow().setWindowed(320, 180);
			minecraft.options.renderDistance().set(Integer.getInteger("cubism.clienttest.crossing.distance", 8));
			ClientDriver.command(minecraft, "gamemode creative");
			ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
			ClientDriver.command(minecraft, "time set noon");
			ClientDriver.command(minecraft, "tp @s " + (rim + 30) + " " + y + " 0.5 -90 35");
		}
		int now = SeamInteraction.regionFace(layout, player.getX(), player.getZ());
		if (now != face) {
			if (ticks > SETTLE) {
				LOGGER.info("CROSS face {} to {} at tick {}, {}", face, now, ticks, player.position());
				crossedAt = ticks;
			}
			face = now;
		}
		if (ticks <= SETTLE) {
			player.setDeltaMovement(Vec3.ZERO);
			if (ticks % 100 == 0) {
				LOGGER.info("CROSS settling {} {}", ticks, TurnedFaces.describe());
			}
			return;
		}
		// The client may lag behind the flight, so a leg ends by the crossing and not by the clock.
		if (ticks - crossedAt == TURN) {
			LOGGER.info("CROSS crossing {}: {} chunks came and {} went around it, {}", ++crossings, loads, unloads, TurnedFaces.describe());
			loads = 0;
			unloads = 0;
			back = !back;
		}
		if (crossings == CROSSINGS || ticks > SETTLE + 1600) {
			report();
			minecraft.stop();
			ticks = Integer.MIN_VALUE;
			return;
		}
		// The edge lies along z on both faces, so the same two directions hold on both.
		player.setYRot(back ? 90.0F : -90.0F);
		minecraft.options.keyUp.setDown(true);
	}

	private static void report() {
		LOGGER.info("CROSS away from the edge: {}", describe(AWAY));
		LOGGER.info("CROSS at the edge: {}", describe(NEAR));
		synchronized (TICKS) {
			LOGGER.info("CROSS server ticks: {}", describe(TICKS));
		}
	}

	private static String describe(List<Double> values) {
		List<Double> sorted = values.stream().sorted().toList();
		if (sorted.isEmpty()) {
			return "none";
		}
		return String.format("%d, median %.0f ms, p95 %.0f ms, max %.0f ms", sorted.size(), sorted.get(sorted.size() / 2),
			sorted.get(Mth.clamp(sorted.size() * 95 / 100, 0, sorted.size() - 1)), sorted.getLast());
	}
}

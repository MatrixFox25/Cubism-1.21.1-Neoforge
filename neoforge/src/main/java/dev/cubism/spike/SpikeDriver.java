package dev.cubism.spike;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.FlatLevelSource;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.flat.FlatLevelGeneratorPresets;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * THROWAWAY (Phase 4): makes a void world, builds the terrain, flies the camera past the edge, saves screenshots,
 * measures frame times with and without the turned face, and quits.
 */
public final class SpikeDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-spike");
	private static final int SETTLE = 30;
	private static final int FRAMES = 240;

	private record Shot(String name, Vec3 eye, Vec3 at) {}

	private static final List<Shot> SHOTS = new ArrayList<>();
	static {
		SHOTS.add(new Shot("corner", new Vec3(112, 112, 74), new Vec3(48, 44, 0)));
		SHOTS.add(new Shot("topdown", new Vec3(57, 150, 0.5), new Vec3(56.9, 60, 0.5)));
		SHOTS.add(new Shot("side", new Vec3(140, 40, 0.5), new Vec3(56, 40, 0.5)));
		SHOTS.add(new Shot("edge_walk", new Vec3(36, 72, 0), new Vec3(70, 56, 0)));
		SHOTS.add(new Shot("at_edge", new Vec3(54, 67, 2), new Vec3(68, 56, 4)));
		for (int i = 0; i < 6; i++) {
			double angle = Math.toRadians(100 - i * 18);
			SHOTS.add(new Shot("sweep" + i, new Vec3(56 + 40 * Math.cos(angle), 56 + 40 * Math.sin(angle), 30 - i * 12), new Vec3(56, 56, 0)));
		}
	}

	private static boolean created;
	private static int ticks;
	private static int shot;
	private static int wait;
	private static int phase;
	private static long lastFrame;
	private static final long[] TIMES = new long[FRAMES];
	private static int frames = -1;

	public static void onTick(ClientTickEvent.Post event) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!created) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				created = true;
				createWorld(minecraft);
			}
			return;
		}
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		var server = minecraft.getSingleplayerServer();
		ticks++;
		if (ticks == 1) {
			minecraft.options.hideGui = true;
			command(minecraft, "gamemode spectator");
			command(minecraft, "time set noon");
			command(minecraft, "tp @s 40 90 40");
			server.execute(() -> {
				Spike.forceLoad(server.overworld());
				Spike.build(server.overworld());
			});
		} else if (ticks == 120) {
			server.execute(() -> Spike.send(server.overworld(), server.getPlayerList().getPlayers().get(0)));
		} else if (ticks == 200) {
			aim(minecraft, SHOTS.get(0));
		} else if (ticks == 240) {
			TurnedFaceRenderer.compile();
		} else if (ticks == 300) {
			LOGGER.info("SPIKE neighbor sections: {} compiled of {}", TurnedFaceRenderer.compiledCount(), TurnedFaceRenderer.sectionCount());
			// Says which terrain renderer is in charge: Sodium replaces this text.
			LOGGER.info("SPIKE terrain renderer reports: {}", minecraft.levelRenderer.getSectionStatistics());
			wait = SETTLE;
		} else if (ticks > 300) {
			run(minecraft);
		}
	}

	private static void run(Minecraft minecraft) {
		if (--wait > 0) {
			return;
		}
		if (shot < SHOTS.size()) {
			Shot current = SHOTS.get(shot);
			Screenshot.grab(minecraft.gameDirectory, "spike_" + current.name() + ".png", minecraft.getMainRenderTarget(), message -> {});
			LOGGER.info("SPIKE shot {}: {} neighbor layer draws", current.name(), TurnedFaceRenderer.drawn);
			if (++shot < SHOTS.size()) {
				aim(minecraft, SHOTS.get(shot));
				wait = SETTLE;
			} else {
				aim(minecraft, SHOTS.get(0));
				wait = SETTLE;
			}
		} else if (phase < 6 && frames < 0) {
			// Alternate with and without the turned face, so that drift in the machine shows up.
			TurnedFaceRenderer.draw = phase % 2 == 0;
			TurnedFaceRenderer.drawNanos = 0;
			frames = 0;
			lastFrame = 0;
			wait = 1;
		} else if (phase >= 6) {
			minecraft.stop();
		}
	}

	public static void onFrame(RenderFrameEvent.Post event) {
		if (frames < 0 || frames >= FRAMES) {
			return;
		}
		long now = System.nanoTime();
		if (lastFrame != 0) {
			TIMES[frames++] = now - lastFrame;
		}
		lastFrame = now;
		if (frames == FRAMES) {
			long[] sorted = TIMES.clone();
			Arrays.sort(sorted);
			LOGGER.info("SPIKE frames turned={} median={}ms p90={}ms drawCpu={}ms", TurnedFaceRenderer.draw, sorted[FRAMES / 2] / 1e6,
				sorted[FRAMES * 9 / 10] / 1e6, TurnedFaceRenderer.drawNanos / 1e6 / FRAMES);
			frames = -1;
			phase++;
			TurnedFaceRenderer.draw = true;
		}
	}

	private static void createWorld(Minecraft minecraft) {
		minecraft.options.onboardAccessibility = false;
		minecraft.options.renderDistance().set(8);
		minecraft.options.enableVsync().set(false);
		minecraft.options.framerateLimit().set(260);
		minecraft.options.pauseOnLostFocus = false;
		var settings = new LevelSettings("spike" + System.currentTimeMillis(), GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
			new GameRules(), WorldDataConfiguration.DEFAULT);
		minecraft.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings, new WorldOptions(1L, false, false), registries -> {
			var flat = registries.registryOrThrow(Registries.FLAT_LEVEL_GENERATOR_PRESET).getHolderOrThrow(FlatLevelGeneratorPresets.THE_VOID)
				.value().settings();
			return WorldPresets.createNormalWorldDimensions(registries).replaceOverworldGenerator(registries, new FlatLevelSource(flat));
		}, minecraft.screen);
	}

	private static void command(Minecraft minecraft, String command) {
		minecraft.player.connection.sendCommand(command);
	}

	private static void aim(Minecraft minecraft, Shot shot) {
		Vec3 d = shot.at().subtract(shot.eye());
		double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
		double pitch = Math.toDegrees(-Math.atan2(d.y, Math.hypot(d.x, d.z)));
		command(minecraft, "tp @s %.3f %.3f %.3f %.2f %.2f".formatted(shot.eye().x, shot.eye().y - 1.62, shot.eye().z, yaw, pitch));
	}
}

package dev.cubism.neoforge.clienttest;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.TurnedFaces;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Takes screenshots of the world {@code tour} in the saves of the client test, for a look at natural terrain. Each line of
 * the file given by {@code -Ptour} is a stop: name, time of day, render distance, x, y, z in storage, yaw, pitch and
 * the ticks to wait there. A line that starts with {@code /} runs as a command.
 */
final class TourDriver {
	static final String FILE = System.getProperty("cubism.clienttest.tour");
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");

	private static boolean opened;
	private static List<String> lines;
	private static int next;
	private static int wait;
	private static String[] stop;

	private TourDriver() {
	}

	static void tick(Minecraft minecraft) {
		if (!opened) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				opened = true;
				minecraft.options.onboardAccessibility = false;
				minecraft.options.pauseOnLostFocus = false;
				minecraft.options.hideGui = true;
				minecraft.options.cloudStatus().set(net.minecraft.client.CloudStatus.FANCY);
				minecraft.createWorldOpenFlows().openWorld("tour", minecraft::stop);
			}
			return;
		}
		// A world that nobody opened by hand yet asks about its experimental settings first.
		if (minecraft.screen instanceof BackupConfirmScreen screen) {
			for (var child : screen.children()) {
				if (child instanceof Button button && button.getMessage().equals(Component.translatable("selectWorld.backupJoinSkipButton"))) {
					button.onPress();
					return;
				}
			}
		}
		var player = minecraft.player;
		if (minecraft.level == null || player == null) {
			return;
		}
		if (lines == null) {
			try {
				lines = Files.readAllLines(Path.of(FILE)).stream().filter(line -> !line.isBlank()).toList();
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
			ClientDriver.command(minecraft, "gamemode spectator");
			ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
			ClientDriver.command(minecraft, "gamerule doWeatherCycle false");
			var layout = SeamLayout.of(minecraft.level);
			if (layout != null) {
				LOGGER.info("TOUR radius {} center {} stratosphere {} side space {} east at {}", layout.radius, layout.centerY, layout.stratosphereTop(),
					layout.sideSpaceLevel(), layout.offsetX(1));
			}
			wait = 40;
		}
		player.setDeltaMovement(Vec3.ZERO);
		if (stop != null) {
			player.setYRot(Float.parseFloat(stop[6]));
			player.setXRot(Float.parseFloat(stop[7]));
		}
		if (--wait > 0) {
			return;
		}
		if (stop != null) {
			SeamLayout layout = SeamLayout.of(minecraft.level);
			LOGGER.info("TOUR {} at {} face {} fps {} {}", stop[0], player.position(), layout == null ? "none" : layout.regionOfX(player.getBlockX()),
				minecraft.getFps(), TurnedFaces.describe());
			ClientDriver.shot(minecraft, stop[0]);
			stop = null;
		}
		if (next == lines.size()) {
			minecraft.stop();
			next++;
			return;
		}
		if (next > lines.size()) {
			return;
		}
		String line = lines.get(next++);
		if (line.startsWith("/")) {
			ClientDriver.command(minecraft, line.substring(1));
			wait = 5;
			return;
		}
		stop = line.trim().split("\\s+");
		wait = Integer.parseInt(stop[8]);
		minecraft.options.renderDistance().set(Integer.parseInt(stop[2]));
		// The options screen does this when it closes. Without it the server keeps to the old distance.
		minecraft.options.broadcastOptions();
		ClientDriver.command(minecraft, "time set " + stop[1]);
		ClientDriver.command(minecraft, "tp @s " + stop[3] + " " + stop[4] + " " + stop[5]);
	}
}

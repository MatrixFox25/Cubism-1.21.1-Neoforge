package dev.cubism.neoforge.clienttest;

import dev.cubism.CubismMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of the scripted run before the world: it picks the cube on the Create World screen, opens the Customize
 * screen and each screen under it, uses them with the mouse and the keys, and saves a screenshot of each step.
 */
final class ScreenDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");

	private static int ticks;
	private static Screen customize;

	private ScreenDriver() {
	}

	/** Runs one tick. True once all screens are done. */
	static boolean tick(Minecraft minecraft) {
		ticks++;
		if (minecraft.screen == null) {
			return false;
		}
		switch (ticks) {
			case 1 -> CreateWorldScreen.openFresh(minecraft, minecraft.screen);
			case 20 -> {
				WorldCreationUiState state = ((CreateWorldScreen) minecraft.screen).getUiState();
				var preset = state.getSettings().worldgenLoadContext().registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(CubismMod.CUBE_PRESET);
				state.setWorldType(new WorldCreationUiState.WorldTypeEntry(preset));
				LOGGER.info("SCREEN editor {} for the cube", state.getPresetEditor() != null);
				minecraft.setScreen(state.getPresetEditor().createEditScreen((CreateWorldScreen) minecraft.screen, state.getSettings()));
				customize = minecraft.screen;
			}
			case 40 -> shot(minecraft, "g1_customize_start");
			case 240 -> {
				shot(minecraft, "g2_customize");
				describe(minecraft.screen);
			}
			case 241 -> drag(minecraft, 80, 30);
			case 260 -> shot(minecraft, "g3_turned");
			case 261 -> click(minecraft, minecraft.screen.width / 2.0, minecraft.screen.height / 2.0);
			case 300 -> shot(minecraft, "g4_face");
			case 301 -> press(minecraft, "cubism.customize.settings");
			case 320 -> {
				shot(minecraft, "g5_settings");
				describe(minecraft.screen);
				minecraft.screen.onClose();
			}
			case 330 -> press(minecraft, "cubism.customize.presets");
			case 350 -> {
				list(minecraft, 4);
				shot(minecraft, "g6_presets");
				describe(minecraft.screen);
			}
			case 352 -> press(minecraft, "cubism.customize.presets.use");
			case 560 -> {
				shot(minecraft, "g7_preset_used");
				describe(minecraft.screen);
			}
			case 561 -> press(minecraft, "cubism.customize.layers");
			case 565 -> press(minecraft, "cubism.customize.terrain");
			case 640 -> {
				shot(minecraft, "g8_flat");
				describe(minecraft.screen);
			}
			case 641 -> press(minecraft, "block.minecraft.grass_block");
			case 660 -> {
				shot(minecraft, "g9_blocks");
				minecraft.screen.onClose();
			}
			case 670 -> minecraft.screen.onClose();
			case 690 -> {
				shot(minecraft, "g10_create_world");
				LOGGER.info("SCREEN back on {}", minecraft.screen.getClass().getSimpleName());
				minecraft.screen.onClose();
			}
			default -> {
			}
		}
		return ticks > 710;
	}

	private static List<AbstractWidget> widgets(Screen screen) {
		List<AbstractWidget> widgets = new ArrayList<>();
		for (GuiEventListener child : screen.children()) {
			if (child instanceof AbstractWidget widget && widget.visible) {
				widgets.add(widget);
			}
		}
		return widgets;
	}

	private static void describe(Screen screen) {
		LOGGER.info("SCREEN {} {}x{}", screen.getClass().getSimpleName(), screen.width, screen.height);
		for (AbstractWidget widget : widgets(screen)) {
			LOGGER.info("SCREEN   {} [{}] at {} {} size {} {} active {}", widget.getClass().getSimpleName(), widget.getMessage().getString(),
				widget.getX(), widget.getY(), widget.getWidth(), widget.getHeight(), widget.active);
		}
	}

	/** Clicks the first widget whose text comes from a key that starts with this, through the screen as the mouse does. */
	private static void press(Minecraft minecraft, String key) {
		for (AbstractWidget widget : widgets(minecraft.screen)) {
			if (contains(widget.getMessage(), key)) {
				click(minecraft, widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0);
				LOGGER.info("SCREEN pressed [{}], now {}", widget.getMessage().getString(), minecraft.screen.getClass().getSimpleName());
				return;
			}
		}
		LOGGER.error("SCREEN no widget {} on {}", key, minecraft.screen.getClass().getSimpleName());
	}

	private static boolean contains(Component text, String key) {
		return text.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents contents && contents.getKey().startsWith(key)
			|| text.getSiblings().stream().anyMatch(part -> contains(part, key));
	}

	private static void click(Minecraft minecraft, double x, double y) {
		Screen screen = minecraft.screen;
		screen.mouseClicked(x, y, 0);
		screen.mouseReleased(x, y, 0);
	}

	private static void list(Minecraft minecraft, int row) {
		for (AbstractWidget widget : widgets(minecraft.screen)) {
			if (widget instanceof AbstractSelectionList<?> list) {
				click(minecraft, list.getX() + list.getWidth() / 2.0, list.getY() + 4 + 24 * row + 12);
				LOGGER.info("SCREEN selected {}", list.getSelected() != null);
			}
		}
	}

	private static void drag(Minecraft minecraft, double dx, double dy) {
		Screen screen = minecraft.screen;
		double x = screen.width / 2.0;
		double y = screen.height / 2.0;
		boolean taken = screen.mouseClicked(x, y, 0);
		for (int i = 1; i <= 10; i++) {
			screen.mouseDragged(x + dx * i / 10, y + dy * i / 10, 0, dx / 10, dy / 10);
		}
		screen.mouseReleased(x + dx, y + dy, 0);
		LOGGER.info("SCREEN preview took the drag: {}", taken);
	}

	private static void shot(Minecraft minecraft, String name) {
		Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> {});
	}
}

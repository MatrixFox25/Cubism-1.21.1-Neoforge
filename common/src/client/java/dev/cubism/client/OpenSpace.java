package dev.cubism.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;

import java.util.function.Predicate;

/**
 * Levels of other mods in which a player floats as in the space region of a cube past the exosphere. There is no cube in them,
 * but the view, the mouse and the movement of the player are those of {@link CubeFlight}: a player who leaves the space region
 * for such a level, or comes back from it, keeps its view frame, so the screen does not roll on the way.
 */
public final class OpenSpace {
	private static Predicate<ClientLevel> levels = level -> false;

	private OpenSpace() {}

	/** Says which levels are open space. There is one rule at most. A level with a cube is never one. */
	public static void setLevels(Predicate<ClientLevel> rule) {
		levels = rule;
	}

	static boolean in(Level level) {
		return level instanceof ClientLevel client && levels.test(client);
	}
}

package dev.cubism.client.compat.sodium;

import net.minecraft.client.multiplayer.ClientLevel;

/** Implemented by the chunk tracker of Sodium, which does not know its level. */
public interface LevelTracker {
	void cubism$setLevel(ClientLevel level);
}

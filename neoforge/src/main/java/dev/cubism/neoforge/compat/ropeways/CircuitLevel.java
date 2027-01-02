package dev.cubism.neoforge.compat.ropeways;

import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The ropes of a level do not know the level. */
public interface CircuitLevel {
	@Nullable Level cubism$level();
}

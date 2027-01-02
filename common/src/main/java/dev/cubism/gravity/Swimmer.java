package dev.cubism.gravity;

import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The local player, whose client knows where the view shows up. The server does not load client classes. */
public interface Swimmer {
	/** Where a jump pushes a player who floats with no pull, as a unit vector, or null where the cube tells it. */
	@Nullable Vec3 cubism$swimUp();
}

package dev.cubism.neoforge.compat.bits_n_bobs;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The frame of a chain, which is that of its first cogwheel. It gives places as they show on the face of another place. */
public interface EdgeSpace {
	void cubism$in(Level level);

	Vec3 cubism$near(Vec3 pos, Vec3 near);
}

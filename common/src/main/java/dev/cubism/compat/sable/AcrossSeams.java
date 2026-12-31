package dev.cubism.compat.sable;

import net.minecraft.server.level.ServerLevel;

/** A block reader of Sable that can read the blocks across a seam. Only the one for the ground of the physics does. */
public interface AcrossSeams {
	void cubism$readAcrossSeams(ServerLevel level);
}

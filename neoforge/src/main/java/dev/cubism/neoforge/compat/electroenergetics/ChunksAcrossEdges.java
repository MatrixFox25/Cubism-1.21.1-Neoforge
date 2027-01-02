package dev.cubism.neoforge.compat.electroenergetics;

import it.unimi.dsi.fastutil.longs.LongSet;

/** The square of chunks around a player that wires are sent for, with the chunks of other faces. */
public interface ChunksAcrossEdges {
	LongSet cubism$others();

	void cubism$others(LongSet chunks);
}

package dev.cubism.neoforge.client;

import net.minecraft.world.level.chunk.LevelChunk;

/** The chunks that the client holds in a cube world, see {@code ClientChunkCacheMixin}. */
public interface SeamChunks {
	java.util.Collection<LevelChunk> cubism$chunks();
}

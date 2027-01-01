package dev.cubism.neoforge.compat.imm_ptl.mixin;

import dev.cubism.neoforge.client.SeamChunks;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlClientChunkMap;

import java.util.Collection;

/**
 * Immersive Portals keeps the chunks of the client in a map of its own, which has room for every face. The store of
 * {@code ClientChunkCacheMixin} stays empty with it, and the other faces were not drawn.
 */
@Mixin(value = ImmPtlClientChunkMap.class, remap = false)
public abstract class ImmPtlClientChunkMapMixin implements SeamChunks {
	@Shadow
	@Final
	protected Long2ObjectOpenHashMap<LevelChunk> chunkMapForMainThread;

	@Override
	public Collection<LevelChunk> cubism$chunks() {
		return this.chunkMapForMainThread.values();
	}
}

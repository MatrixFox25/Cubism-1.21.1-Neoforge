package dev.cubism.spike.mixin;

import dev.cubism.spike.Spike;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMaps;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/** THROWAWAY (Phase 4): keeps the chunks of the neighbor face beside the view range. */
@Mixin(ClientChunkCache.class)
abstract class ClientChunkCacheMixin {
	@Shadow
	@Final
	ClientLevel level;

	@Unique
	private final Long2ObjectMap<LevelChunk> cubism$neighbors = Long2ObjectMaps.synchronize(new Long2ObjectOpenHashMap<>());

	@Inject(method = "replaceWithPacketData", at = @At("HEAD"), cancellable = true)
	private void cubism$keepNeighbor(int x, int z, FriendlyByteBuf buffer, CompoundTag heightmaps,
			Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities, CallbackInfoReturnable<LevelChunk> cir) {
		if (Spike.ENABLED && Spike.isNeighborChunk(x)) {
			LevelChunk chunk = this.cubism$neighbors.computeIfAbsent(ChunkPos.asLong(x, z), key -> new LevelChunk(this.level, new ChunkPos(x, z)));
			chunk.replaceWithPacketData(buffer, heightmaps, blockEntities);
			this.level.onChunkLoaded(chunk.getPos());
			cir.setReturnValue(chunk);
		}
	}

	@Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"), cancellable = true)
	private void cubism$readNeighbor(int x, int z, ChunkStatus status, boolean load, CallbackInfoReturnable<LevelChunk> cir) {
		LevelChunk chunk = this.cubism$neighbors.get(ChunkPos.asLong(x, z));
		if (chunk != null) {
			cir.setReturnValue(chunk);
		}
	}
}

package dev.cubism.neoforge.clientmixin;

import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.sodium.SodiumLink;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.SeamChunks;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

/**
 * In a cube world the client gets chunks of other faces, which are stored far outside the square of the view range.
 * All chunks of such a world are kept in one map in place of the vanilla square, so none is moved or lost when the
 * player crosses an edge and the center of the square jumps.
 */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCacheMixin implements SeamChunks {
	@Shadow @Final ClientLevel level;

	/** Section compile workers read chunks while the client thread adds and drops them. */
	@Unique private final java.util.Map<Long, LevelChunk> cubism$chunks = new java.util.concurrent.ConcurrentHashMap<>();

	@Override
	public java.util.Collection<LevelChunk> cubism$chunks() {
		return this.cubism$chunks.values();
	}

	@Unique
	private static Long cubism$key(int x, int z) {
		// Long.hashCode of a packed position is x ^ z, which many chunks share. The mix is bijective.
		return it.unimi.dsi.fastutil.HashCommon.mix(ChunkPos.asLong(x, z));
	}

	@Inject(method = "replaceWithPacketData", at = @At("HEAD"), cancellable = true)
	private void cubism$store(int x, int z, FriendlyByteBuf buffer, CompoundTag heightmaps,
			Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> blockEntities, CallbackInfoReturnable<LevelChunk> cir) {
		if (SeamLayout.of(this.level) == null) {
			return;
		}
		LevelChunk chunk = this.cubism$chunks.computeIfAbsent(cubism$key(x, z), key -> new LevelChunk(this.level, new ChunkPos(x, z)));
		chunk.replaceWithPacketData(buffer, heightmaps, blockEntities);
		this.level.onChunkLoaded(chunk.getPos());
		if (SeamClient.SODIUM) {
			SodiumLink.blockData(this.level, x, z);
		}
		NeoForge.EVENT_BUS.post(new ChunkEvent.Load(chunk, false));
		cir.setReturnValue(chunk);
	}

	@Inject(method = "replaceBiomes", at = @At("HEAD"), cancellable = true)
	private void cubism$biomes(int x, int z, FriendlyByteBuf buffer, CallbackInfo ci) {
		LevelChunk chunk = this.cubism$chunks.get(cubism$key(x, z));
		if (chunk != null) {
			chunk.replaceBiomes(buffer);
			ci.cancel();
		}
	}

	@Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/status/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/LevelChunk;", at = @At("HEAD"), cancellable = true)
	private void cubism$get(int x, int z, ChunkStatus status, boolean load, CallbackInfoReturnable<LevelChunk> cir) {
		if (!this.cubism$chunks.isEmpty()) {
			LevelChunk chunk = this.cubism$chunks.get(cubism$key(x, z));
			if (chunk != null) {
				cir.setReturnValue(chunk);
			}
		}
	}

	@Inject(method = "drop", at = @At("HEAD"), cancellable = true)
	private void cubism$drop(ChunkPos pos, CallbackInfo ci) {
		LevelChunk chunk = this.cubism$chunks.remove(cubism$key(pos.x, pos.z));
		if (chunk != null) {
			NeoForge.EVENT_BUS.post(new ChunkEvent.Unload(chunk));
			this.level.unload(chunk);
			ci.cancel();
		}
	}
}

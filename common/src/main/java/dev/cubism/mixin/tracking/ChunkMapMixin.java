package dev.cubism.mixin.tracking;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamTrackingView;
import dev.cubism.cube.SeamLayout;
import java.util.Queue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheCenterPacket;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


/** Sends a player the neighbor-face chunks that it can see across seams, together with the vanilla square. */
@Mixin(ChunkMap.class)
public abstract class ChunkMapMixin {
	private static final int SEAM_HOLD_CHUNKS = 4;
	// Only the ground just across a seam skips the queue of the square. More of it held back the chunks under the player,
	// as a chunk is sent only when its neighbors are generated too.
	private static final int SEAM_NEAR_CHUNKS = 2;
	// Light reaches 15 blocks from a seam, and half a chunk is 8.
	private static final int LIGHT_REACH = 24;

	@Shadow @Final ServerLevel level;

	@Shadow
	abstract int getPlayerViewDistance(ServerPlayer player);

	@Shadow
	protected abstract void applyChunkTrackingView(ServerPlayer player, ChunkTrackingView next);

	@Shadow
	protected abstract void markChunkPendingToSend(ServerPlayer player, ChunkPos pos);

	@Shadow
	private static void dropChunk(ServerPlayer player, ChunkPos pos) {
		throw new AssertionError();
	}

	@Inject(method = "scheduleChunkLoad", at = @At("HEAD"))
	private void cubism$countLoad(CallbackInfoReturnable<?> cir) {
		LoadTrace.LOADS.incrementAndGet();
	}

	@Inject(method = "save", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/storage/ChunkSerializer;write(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ChunkAccess;)Lnet/minecraft/nbt/CompoundTag;"))
	private void cubism$countSave(CallbackInfoReturnable<Boolean> cir) {
		LoadTrace.SAVES.incrementAndGet();
	}

	/** Unloads that the running pass may still take, see {@link #cubism$countUnloads}. */
	@Unique
	private int cubism$unloadsLeft;

	/**
	 * The unload of a chunk that still generates puts itself back in the queue. A pass that has time without end, as the
	 * one of a closing server, then took it again and again, and the server thread never got to the tasks that finish the
	 * chunk: the game hung on "Saving worlds". The generation of a cube is slow enough that leaving soon after a long
	 * flight did this. A pass now takes each unload that waits at its start once.
	 */
	@ModifyExpressionValue(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;size()I"))
	private int cubism$countUnloads(int size) {
		this.cubism$unloadsLeft = size;
		return size;
	}

	@WrapOperation(method = "processUnloads", at = @At(value = "INVOKE", target = "Ljava/util/Queue;poll()Ljava/lang/Object;"))
	private Object cubism$eachUnloadOnce(Queue<Runnable> queue, Operation<Object> original) {
		return this.cubism$unloadsLeft-- > 0 ? original.call(queue) : null;
	}

	@Inject(method = "updateChunkTracking", at = @At("HEAD"), cancellable = true)
	private void cubism$seamTracking(ServerPlayer player, CallbackInfo ci) {
		SeamLayout layout = SeamLayout.of(this.level);
		if (layout == null) {
			return;
		}
		ci.cancel();
		int viewDistance = this.getPlayerViewDistance(player);
		// Vanilla counts the distance from the chunk of the player, which reaches about one chunk further than the
		// distance from the player itself. Without the extra chunk, the far ring of a face showed only while the player
		// stood on that face.
		int seamDistance = viewDistance + 1;
		LongOpenHashSet seamChunks = new LongOpenHashSet();
		layout.collectNeighborChunks(player.getBlockX(), player.getBlockY(), player.getBlockZ(), seamDistance, seamChunks);
		if (player.getChunkTrackingView() instanceof SeamTrackingView previous) {
			// A chunk that just left the distance stays for a few chunks of walking, so that moving along an edge does
			// not drop and send the chunks at the border of the distance again and again. The square of the face that
			// the player just left stays too, so that a crossing does not drop it and send it again as seam chunks.
			LongOpenHashSet loose = new LongOpenHashSet();
			layout.collectNeighborChunks(player.getBlockX(), player.getBlockY(), player.getBlockZ(), seamDistance + SEAM_HOLD_CHUNKS, loose);
			previous.forEach(pos -> {
				if (loose.contains(pos.toLong())) {
					seamChunks.add(pos.toLong());
				}
			});
		}
		LongOpenHashSet nearSeamChunks = new LongOpenHashSet();
		layout.collectNeighborChunks(player.getBlockX(), player.getBlockY(), player.getBlockZ(), Math.min(viewDistance, SEAM_NEAR_CHUNKS), nearSeamChunks);
		LongOpenHashSet simulatedSeamChunks = new LongOpenHashSet();
		int simulationDistance = Math.min(viewDistance, this.level.getServer().getPlayerList().getSimulationDistance());
		layout.collectNeighborChunks(player.getBlockX(), player.getBlockY(), player.getBlockZ(), simulationDistance, simulatedSeamChunks);
		int region = layout.regionAt(player.getBlockX(), player.getBlockZ());
		int regionX = layout.offsetX(region < 0 ? layout.faceIndexAt(player.getBlockX()) : region);
		int half = region == SeamLayout.SPACE ? SeamLayout.SPACE_HALF : layout.spacing / 2;
		SeamTrackingView next = new SeamTrackingView(
			new ChunkTrackingView.Positioned(player.chunkPosition(), viewDistance),
			SectionPos.blockToSectionCoord(regionX - half), SectionPos.blockToSectionCoord(regionX + half),
			SectionPos.blockToSectionCoord(-half), SectionPos.blockToSectionCoord(half),
			seamChunks, nearSeamChunks, simulatedSeamChunks
		);
		if (!next.equals(player.getChunkTrackingView())) {
			next.addTickets(this.level, player);
			this.applyChunkTrackingView(player, next);
		}
	}

	/** Vanilla diffs only two square views. For any other pair it drops every chunk and sends every chunk again. */
	@Inject(method = "applyChunkTrackingView", at = @At("HEAD"), cancellable = true)
	private void cubism$applySeamView(ServerPlayer player, ChunkTrackingView next, CallbackInfo ci) {
		ChunkTrackingView previous = player.getChunkTrackingView();
		if (!(next instanceof SeamTrackingView) && !(previous instanceof SeamTrackingView)) {
			return;
		}
		ci.cancel();
		if (player.level() != this.level) {
			return;
		}
		if (next instanceof SeamTrackingView to && !(previous instanceof SeamTrackingView from && from.base().center().equals(to.base().center()))) {
			player.connection.send(new ClientboundSetChunkCacheCenterPacket(to.base().center().x, to.base().center().z));
		}
		SeamTrackingView.difference(previous, next, pos -> this.markChunkPendingToSend(player, pos), pos -> dropChunk(player, pos));
		player.setChunkTrackingView(next);
	}

	// A player near a seam counts as close to the spawn chunks across it, at the distance the seam shows.
	@WrapOperation(method = "playerIsCloseEnoughForSpawning", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap;euclideanDistanceSquared(Lnet/minecraft/world/level/ChunkPos;Lnet/minecraft/world/entity/Entity;)D"))
	private double cubism$playerInChunkRegion(ChunkPos pos, Entity player, Operation<Double> original) {
		SeamLayout layout = SeamLayout.of(this.level);
		if (layout == null) {
			return original.call(pos, player);
		}
		Vec3 shown = SeamInteraction.intoRegionOf(layout, player.position(), pos.getMiddleBlockX(), pos.getMiddleBlockZ());
		double x = shown.x - pos.getMiddleBlockX();
		double z = shown.z - pos.getMiddleBlockZ();
		return x * x + z * z;
	}

	// The ticket count of vanilla only knows players in the same storage area. TRUE goes to the exact distance check.
	@ModifyExpressionValue(
		method = {"anyPlayerCloseEnoughForSpawning", "getPlayersCloseForSpawning"},
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ChunkMap$DistanceManager;hasPlayersNearby(J)Z")
	)
	private boolean cubism$exactCheckAcrossSeams(boolean nearby) {
		return nearby || SeamLayout.of(this.level) != null;
	}

	/**
	 * Vanilla sends a light change only to players that have the chunk at the rim of their view. The clients of the others
	 * work it out from the block changes. Next to an edge the light also comes in from another face, and a chunk that was
	 * sent before that light arrived kept its old light. So a change there goes to every player that has the chunk.
	 */
	@ModifyVariable(method = "getPlayers(Lnet/minecraft/world/level/ChunkPos;Z)Ljava/util/List;", at = @At("HEAD"), argsOnly = true)
	private boolean cubism$sendLightAtEdge(boolean rimOnly, ChunkPos pos) {
		if (!rimOnly) {
			return false;
		}
		SeamLayout layout = SeamLayout.of(this.level);
		return layout == null || !layout.inRegion(pos.getMiddleBlockX(), pos.getMiddleBlockZ())
			|| !layout.nearEdge(pos.getMiddleBlockX(), pos.getMiddleBlockZ(), LIGHT_REACH);
	}
}

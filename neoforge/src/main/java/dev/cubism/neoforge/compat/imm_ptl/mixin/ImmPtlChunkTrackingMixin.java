package dev.cubism.neoforge.compat.imm_ptl.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamTrackingView;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import qouteall.imm_ptl.core.chunk_loading.ChunkLoader;
import qouteall.imm_ptl.core.chunk_loading.ChunkVisibility;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Immersive Portals replaces the chunk tracking of vanilla, and with it the view that shows the faces across the seams. It
 * took the square of chunks around the stored position of the player. The faces across the edges were then empty, and a
 * crossing, which moves that position into another region, loaded and sent the whole view distance at once and dropped the
 * face behind the player.
 */
@Mixin(value = ImmPtlChunkTracking.class, remap = false)
public abstract class ImmPtlChunkTrackingMixin {
	/** The views are kept here, as the player has none of its own: the mod cancels the code that gives it one. */
	@Unique
	private static final Map<ServerPlayer, SeamTrackingView> cubism$views = new WeakHashMap<>();

	@WrapOperation(
		method = "updateForPlayer",
		at = @At(value = "INVOKE", target = "Lqouteall/imm_ptl/core/chunk_loading/ChunkLoader;foreachChunkPos(Lqouteall/imm_ptl/core/chunk_loading/ChunkLoader$ChunkPosConsumer;)V")
	)
	private static void cubism$loadAcrossSeams(
		ChunkLoader loader, ChunkLoader.ChunkPosConsumer consumer, Operation<Void> original, @Local(argsOnly = true) ServerPlayer player
	) {
		SeamLayout layout = SeamLayout.of(player.level());
		// The other loaders are for what shows through portals.
		if (layout == null || !loader.equals(ChunkVisibility.playerDirectLoader(player))) {
			original.call(loader, consumer);
			return;
		}
		SeamTrackingView view = SeamTrackingView.around(layout, player, loader.radius(), cubism$views.get(player));
		cubism$views.put(player, view);
		view.forEach(pos -> {
			Vec3 shown = SeamInteraction.intoRegionOf(layout, player.position(), pos.getMiddleBlockX(), pos.getMiddleBlockZ());
			int distance = Math.max(Math.abs((Mth.floor(shown.x) >> 4) - pos.x), Math.abs((Mth.floor(shown.z) >> 4) - pos.z));
			// A player on one face is deep under the surface of the next one, far from its edge.
			int depth = (layout.surfaceY - Mth.floor(shown.y)) >> 4;
			// The mod loads in the order of the distance, and takes a chunk at the radius as the rim of the view.
			consumer.consume(loader.dimension(), pos.x, pos.z, Math.min(Math.max(distance, depth), loader.radius()));
		});
	}

	/** The mod asks this for the players of a light change, and not the chunk map, where {@code ChunkMapMixin} does the same. */
	@ModifyVariable(
		method = "getPlayersViewingChunk(Lnet/minecraft/resources/ResourceKey;IIZ)Ljava/util/List;", at = @At("HEAD"), argsOnly = true
	)
	private static boolean cubism$sendLightAtEdge(boolean rimOnly, ResourceKey<Level> dimension, int chunkX, int chunkZ) {
		MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
		ServerLevel level = rimOnly && server != null ? server.getLevel(dimension) : null;
		return rimOnly && (level == null || !SeamTrackingView.lightCrosses(SeamLayout.of(level), chunkX, chunkZ));
	}
}

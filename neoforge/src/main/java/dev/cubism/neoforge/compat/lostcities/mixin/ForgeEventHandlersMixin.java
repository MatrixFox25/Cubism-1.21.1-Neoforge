package dev.cubism.neoforge.compat.lostcities.mixin;

import dev.cubism.compat.lostcities.CityLimits;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import mcjty.lostcities.setup.ForgeEventHandlers;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.function.Predicate;

/**
 * Some profiles choose the spawn, such as a building or no building. The search went outward from the middle of the up
 * face, over the empty chunks into other faces, and without a result it stopped the game.
 */
@Mixin(value = ForgeEventHandlers.class, remap = false)
public abstract class ForgeEventHandlersMixin {
	@Shadow
	@Final
	private Map<ResourceKey<Level>, BlockPos> spawnPositions;

	@Shadow
	private BlockPos findSafeSpawnPointInChunk(
		Level world, IDimensionInfo provider, Predicate<BlockPos> isSuitable, Predicate<ChunkCoord> isSuitableChunk, int chunkX, int chunkZ
	) {
		throw new AssertionError();
	}

	@Inject(method = "setSpawnPoint", at = @At("HEAD"), cancellable = true)
	private void cubism$spawnOnFace(
		LevelEvent.CreateSpawnPosition event, ServerLevel level, IDimensionInfo provider, Predicate<BlockPos> isSuitable,
		Predicate<ChunkCoord> isSuitableChunk, CallbackInfo ci
	) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null) {
			return;
		}
		ci.cancel();
		BlockPos spawn = this.cubism$searchFaces(layout, level, provider, isSuitable, isSuitableChunk);
		// Without a place the event goes on, and the spawn is that of any cube.
		if (spawn != null) {
			event.getSettings().setSpawn(spawn, 0.0F);
			level.setDefaultSpawnPos(spawn, 0.0F);
			this.spawnPositions.put(level.dimension(), spawn);
			event.setCanceled(true);
		}
	}

	/** The spawn face first, each face in rings from its center. */
	@Unique
	private @Nullable BlockPos cubism$searchFaces(
		SeamLayout layout, ServerLevel level, IDimensionInfo provider, Predicate<BlockPos> isSuitable, Predicate<ChunkCoord> isSuitableChunk
	) {
		int first = CubeSettings.of(level.getChunkSource().getGenerator()).spawnFaceIndex();
		int left = provider.getProfile().SPAWN_CHECK_ATTEMPTS;
		for (int i = 0; i < SeamLayout.FACES.length; i++) {
			int center = layout.offsetX((first + i) % SeamLayout.FACES.length) >> 4;
			for (int ring = 0; ring <= layout.radius >> 4; ring++) {
				for (int x = -ring; x <= ring; x++) {
					for (int z = -ring; z <= ring; z += Math.abs(x) == ring ? 1 : 2 * ring) {
						if (CityLimits.closed(layout, center + x, z)) {
							continue;
						}
						if (left-- <= 0) {
							return null;
						}
						BlockPos found = this.findSafeSpawnPointInChunk(level, provider, isSuitable, isSuitableChunk, center + x, z);
						if (found != null) {
							return found;
						}
					}
				}
			}
		}
		return null;
	}
}

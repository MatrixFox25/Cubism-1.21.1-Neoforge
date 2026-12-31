package dev.cubism.compat.sable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.seam.SeamStates;
import dev.ryanhcode.sable.api.physics.PhysicsPipeline;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * The ground that the physics of Sable knows. Sable gives its engine the blocks of each section near a ship once, and
 * then each block change. Past the wedge of a face the storage holds only cleared air, so a ship that hangs over an edge
 * would sink into the next face. The engine gets the blocks of the owner there, turned into the region of the ship.
 */
public final class ShipTerrain {
	/** How far past the diagonal a block change still reaches a ship, in blocks. No ship is close to that size. */
	private static final double REACH = 128.0;
	private static final int SECTION = 16;

	/** Sections that the engine got while an owner chunk was not loaded, with the owner chunk. */
	private static final Map<ServerLevel, Map<SectionPos, Long>> INCOMPLETE = new WeakHashMap<>();
	/** The section that goes to the engine now, else null. */
	private static @Nullable SectionPos uploading;

	private ShipTerrain() {}

	/** True for a section of a face or of space with positions whose blocks another region stores. */
	public static boolean acrossSeam(ServerLevel level, int x, int y, int z) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null) {
			return false;
		}
		int minX = SectionPos.sectionToBlockCoord(x);
		int minZ = SectionPos.sectionToBlockCoord(z);
		int region = layout.regionAt(minX + SECTION / 2, minZ + SECTION / 2);
		if (region < 0 || region == SeamLayout.SPACE) {
			return region == SeamLayout.SPACE;
		}
		int minY = SectionPos.sectionToBlockCoord(y);
		double past = Math.max(layout.pastWedge(region, minX, minY, minZ), layout.pastWedge(region, minX + SECTION, minY, minZ + SECTION));
		return past > 0.0;
	}

	/** Runs the upload of a section, and keeps the section for {@link #tick} when a block of it was not there yet. */
	public static void upload(ServerLevel level, SectionPos section, Runnable upload) {
		SectionPos before = uploading;
		uploading = section;
		try {
			upload.run();
		} finally {
			uploading = before;
		}
	}

	/** The block that stands at a position past the wedge, turned into its region, or null when the storage holds it. */
	public static @Nullable BlockState blockAcross(ServerLevel level, BlockPos pos) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null) {
			return null;
		}
		int region = layout.regionAt(pos.getX(), pos.getZ());
		if (region < 0 || region != SeamLayout.SPACE && layout.pastWedge(region, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 0.0) {
			return null;
		}
		int[] owner = new int[3];
		if (!(region == SeamLayout.SPACE ? layout.spaceOwnerStorage(pos.getX(), pos.getY(), pos.getZ(), owner)
			: layout.ownerStorage(pos.getX(), pos.getY(), pos.getZ(), owner))) {
			return null;
		}
		int face = layout.faceIndexAt(owner[0]);
		if (face == region || level.isOutsideBuildHeight(owner[1])) {
			return null;
		}
		int chunkX = SectionPos.blockToSectionCoord(owner[0]);
		int chunkZ = SectionPos.blockToSectionCoord(owner[2]);
		LevelChunk chunk = level.getChunkSource().getChunkNow(chunkX, chunkZ);
		if (chunk == null) {
			if (uploading != null) {
				INCOMPLETE.computeIfAbsent(level, l -> new HashMap<>()).put(uploading, ChunkPos.asLong(chunkX, chunkZ));
			}
			return null;
		}
		BlockState state = chunk.getBlockState(new BlockPos(owner[0], owner[1], owner[2]));
		// The space region has the frame of the UP face, and the states only turn between faces.
		return SeamStates.turn(layout, state, face, region == SeamLayout.SPACE ? 0 : region);
	}

	/** Sends the sections again whose owner chunks have loaded since. */
	public static void tick(ServerLevel level, PhysicsPipeline pipeline) {
		Map<SectionPos, Long> incomplete = INCOMPLETE.get(level);
		if (incomplete == null) {
			return;
		}
		Map<SectionPos, Long> ready = new HashMap<>();
		for (Iterator<Map.Entry<SectionPos, Long>> it = incomplete.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<SectionPos, Long> entry = it.next();
			long chunk = entry.getValue();
			if (level.getChunkSource().getChunkNow(ChunkPos.getX(chunk), ChunkPos.getZ(chunk)) != null) {
				ready.put(entry.getKey(), chunk);
				it.remove();
			}
		}
		for (SectionPos section : ready.keySet()) {
			LevelChunk chunk = level.getChunkSource().getChunkNow(section.x(), section.z());
			// Without the chunk the engine has dropped the section, and gets it as a new one.
			if (chunk != null) {
				pipeline.handleChunkSectionAddition(chunk.getSection(chunk.getSectionIndexFromSectionY(section.y())), section.x(), section.y(), section.z(), false);
			}
		}
	}

	/** A block next to an edge also stands past the wedge of the faces beside its own, where a ship can lie on it. */
	public static void changed(SubLevelPhysicsSystem physics, BlockPos pos, BlockState oldState, BlockState newState) {
		ServerLevel level = physics.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null || SubLevelContainer.getContainer(level).getAllSubLevels().isEmpty() || !layout.inRegion(pos.getX(), pos.getZ()) || !layout.insideWedge(pos.getX(), pos.getY(), pos.getZ())) {
			return;
		}
		int face = layout.faceIndexAt(pos.getX());
		int[] at = new int[3];
		for (int other = 0; other < SeamLayout.FACES.length; other++) {
			if (!layout.sharesSeam(face, other)) {
				continue;
			}
			layout.toCube(face, pos.getX(), pos.getY(), pos.getZ(), at);
			layout.toStorage(other, at[0], at[1], at[2], at);
			if (layout.regionAt(at[0], at[2]) != other || level.isOutsideBuildHeight(at[1])
				|| layout.pastWedge(other, at[0] + 0.5, at[1] + 0.5, at[2] + 0.5) > REACH) {
				continue;
			}
			SectionPos section = SectionPos.of(new BlockPos(at[0], at[1], at[2]));
			LevelChunk chunk = level.getChunkSource().getChunkNow(section.x(), section.z());
			// Sable reads the blocks beside the changed one too, and waits for a chunk of them that is not loaded.
			if (chunk != null && level.hasChunksAt(at[0] - 2, at[2] - 2, at[0] + 2, at[2] + 2)) {
				physics.getPipeline().handleBlockChange(section, chunk.getSection(chunk.getSectionIndexFromSectionY(section.y())),
					at[0] & 15, at[1] & 15, at[2] & 15, SeamStates.turn(layout, oldState, face, other), SeamStates.turn(layout, newState, face, other));
				physics.wakeUpObjectsAt(at[0], at[1], at[2]);
			}
		}
	}

	/** The place that stores the block of a position past the wedge of a face, or null for any other position. */
	public static @Nullable BlockPos ownerAcross(ServerLevel level, BlockPos pos) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null || !layout.inRegion(pos.getX(), pos.getZ())) {
			return null;
		}
		BlockPos owner = SeamInteraction.owner(layout, pos);
		return owner.equals(pos) ? null : owner;
	}

	/**
	 * Puts a block of a ship at the place that owns {@code pos}. A block that cannot lie on its side, such as a chest,
	 * drops there with what is in it.
	 */
	public static void place(ServerLevel level, BlockPos pos, BlockPos owner, BlockState state, @Nullable CompoundTag blockEntity) {
		SeamLayout layout = SeamLayout.of(level);
		int from = layout.faceIndexAt(pos.getX());
		int to = layout.faceIndexAt(owner.getX());
		if (!SeamStates.unturnable(layout, state, from, to)) {
			// Its neighbors are not all there yet, so they do not react.
			level.setBlock(owner, SeamStates.turn(layout, state, from, to), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			return;
		}
		BlockEntity held = blockEntity == null ? null : BlockEntity.loadStatic(owner, state, blockEntity, level.registryAccess());
		Block.dropResources(state, level, owner, held);
		if (held instanceof Container container) {
			Containers.dropContents(level, owner, container);
		}
	}
}

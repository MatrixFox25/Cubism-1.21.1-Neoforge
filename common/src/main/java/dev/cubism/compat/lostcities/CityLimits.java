package dev.cubism.compat.lostcities;

import dev.cubism.cube.SeamLayout;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Where The Lost Cities may build on a cube. It plans on the flat storage, where the chunks past an edge are empty and
 * another face follows further out. So a city ends before an edge, as it ends at the sea.
 */
public final class CityLimits {
	/** Blocks without buildings along an edge. The diagonal comes closer with the depth, and cellars and railways go down. */
	private static final int MARGIN = 16;
	/** How much more the ground may differ from the city for each block into the margin. */
	private static final int SLOPE = 6;

	private CityLimits() {}

	/** True for a chunk of a cube that lies past the margin of its face, or off the faces. */
	public static boolean closed(ResourceKey<Level> dimension, int chunkX, int chunkZ) {
		SeamLayout layout = SeamLayout.ofServerLevel(dimension);
		return layout != null && closed(layout, chunkX, chunkZ);
	}

	public static boolean closed(ChunkCoord coord) {
		return closed(coord.dimension(), coord.chunkX(), coord.chunkZ());
	}

	public static boolean closed(SeamLayout layout, int chunkX, int chunkZ) {
		int x = (chunkX << 4) + 8 - layout.offsetX(layout.faceIndexAt(chunkX << 4));
		int z = (chunkZ << 4) + 8;
		return Math.max(Math.abs(x), Math.abs(z)) + 8 > layout.radius - MARGIN;
	}

	/** True when both chunks may hold a city and lie on one face, so that a straight or bent road between them does too. */
	public static boolean sameFace(ResourceKey<Level> dimension, int chunkX, int chunkZ, int otherX, int otherZ) {
		SeamLayout layout = SeamLayout.ofServerLevel(dimension);
		return layout == null || !closed(layout, chunkX, chunkZ) && !closed(layout, otherX, otherZ)
			&& layout.faceIndexAt(chunkX << 4) == layout.faceIndexAt(otherX << 4);
	}

	/**
	 * Lost Cities pulls the ground around a city to its height. The next face does not do the same, so the pull has to
	 * end at the edge. This is the difference to the wanted height that a column may keep.
	 */
	public static int freedom(@Nullable SeamLayout layout, BlockPos column) {
		if (layout == null) {
			return 0;
		}
		int x = Math.abs(column.getX() - layout.offsetX(layout.faceIndexAt(column.getX())));
		return Math.max(0, Math.max(x, Math.abs(column.getZ())) - (layout.radius - MARGIN)) * SLOPE;
	}

	public static @Nullable SeamLayout layout(IDimensionInfo info) {
		return SeamLayout.of(info.getWorld().getLevel());
	}
}

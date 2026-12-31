package dev.cubism.worldgen.structure;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Vec3i;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Random;

/**
 * Where the strongholds of a cube world start. Vanilla puts them on rings around the world origin, and the origin of a
 * cube world is a point on one face. Here the strongholds share the faces out evenly, and the faces come from the seed.
 * The count grows with the size of the cube: one at the smallest size, three at 128 chunks across, and past that one
 * for each area that holds one in the first vanilla ring, up to the 128 of vanilla. A face with more than one splits
 * into a grid with one in each cell. The start is away from the edges of the face, so that the whole stronghold fits
 * in the wedge of the face at its depth.
 */
public final class StrongholdPositions {
	private static final int MIN_DIAMETER_CHUNKS = 24;
	private static final int MAX_DIAMETER_CHUNKS = 128;
	private static final int SMALL_MAX = 3;
	private static final int MAX_STRONGHOLDS = 128;
	/** The first vanilla ring holds 3 strongholds within 2816 blocks of the origin, which is 1 in about this many square blocks. */
	private static final double AREA_PER_STRONGHOLD = 6.0 * 2048 * 2048 / SMALL_MAX;
	/** In a grid cell, the start keeps this share of the cell clear at each side, so two cells do not put theirs side by side. */
	private static final double CELL_MARGIN = 0.2;
	/** The largest reach of a stronghold from its start, in blocks, and the least depth that vanilla gives it. */
	private static final int REACH = 64;
	private static final int LEAST_DEPTH = 11;
	private static final int MOD_SALT = 30084234;

	private StrongholdPositions() {
	}

	/** 1 up to 49 chunks across, 2 up to 101, and 3 from there. The Nether places its fortresses and bastions by this count. */
	public static int smallCount(int diameterChunks) {
		double step = (double) (diameterChunks - MIN_DIAMETER_CHUNKS) / (MAX_DIAMETER_CHUNKS - MIN_DIAMETER_CHUNKS);
		return Math.max(1, Math.min(SMALL_MAX, (int) Math.round(1 + (SMALL_MAX - 1) * step)));
	}

	/** The number of strongholds: {@link #smallCount}, and past 128 chunks across, one for each share of the surface area. */
	public static int count(int diameterChunks) {
		double width = diameterChunks * 16.0;
		int byArea = (int) Math.min(MAX_STRONGHOLDS, Math.round(6.0 * width * width / AREA_PER_STRONGHOLD));
		return Math.max(smallCount(diameterChunks), byArea);
	}

	/**
	 * The structure sets with the strongholds of a mod on the positions of a cube. A mod spreads its strongholds over a
	 * world without an end, or puts them on rings of its own, and a small cube got none. A set of concentric rings takes
	 * the {@link #positions}.
	 */
	public static List<Holder<StructureSet>> place(List<Holder<StructureSet>> sets) {
		List<Holder<StructureSet>> result = new ArrayList<>(sets.size());
		for (Holder<StructureSet> set : sets) {
			boolean ofMod = !set.is(BuiltinStructureSets.STRONGHOLDS) && !(set.value().placement() instanceof ConcentricRingsStructurePlacement)
				&& isStronghold(set.value());
			// Count 0 keeps vanilla from searching for ring positions that are replaced anyway.
			result.add(!ofMod ? set : Holder.direct(new StructureSet(set.value().structures(), new ConcentricRingsStructurePlacement(
				Vec3i.ZERO, StructurePlacement.FrequencyReductionMethod.DEFAULT, 1.0F, MOD_SALT, Optional.empty(), 0, 0, 0, HolderSet.empty()
			))));
		}
		return result;
	}

	/** Whether an eye of ender leads to every structure of the set. */
	public static boolean isStronghold(StructureSet set) {
		return !set.structures().isEmpty() && set.structures().stream().allMatch(entry -> entry.structure().is(StructureTags.EYE_OF_ENDER_LOCATED));
	}

	public static List<ChunkPos> positions(SeamLayout layout, long seed) {
		Random random = new Random(seed * 0x9E3779B97F4A7C15L + 0x5712);
		List<Integer> faces = new ArrayList<>();
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			faces.add(face);
		}
		Collections.shuffle(faces, random);
		// A start this far out keeps all of its reach in the wedge down to REACH + LEAST_DEPTH under the surface. A deeper one
		// is lifted by StructureMargins#settle. Small cubes keep the middle third, which leaves room for the lift.
		int r = layout.radius;
		int spread = Math.max(0, Math.max(Math.min(r / 3, r - LEAST_DEPTH - REACH), r - LEAST_DEPTH - 2 * REACH));
		List<ChunkPos> positions = new ArrayList<>();
		int count = count(layout.radius / 8);
		int faceCount = faces.size();
		for (int i = 0; i < count; i++) {
			int onFace = count / faceCount + (i % faceCount < count % faceCount ? 1 : 0);
			int grid = (int) Math.ceil(Math.sqrt(onFace));
			int slot = i / faceCount;
			double cell = 2.0 * spread / grid;
			double margin = grid > 1 ? CELL_MARGIN : 0.0;
			double u = -spread + (slot % grid + margin + (1 - 2 * margin) * random.nextDouble()) * cell;
			double v = -spread + (slot / grid + margin + (1 - 2 * margin) * random.nextDouble()) * cell;
			int centerX = layout.offsetX(faces.get(i % faceCount));
			positions.add(new ChunkPos(Math.floorDiv(centerX + (int) Math.round(u), 16), Math.floorDiv((int) Math.round(v), 16)));
		}
		return positions;
	}
}

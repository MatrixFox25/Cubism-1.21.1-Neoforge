package dev.cubism.compat.terrablender;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeClimate;
import net.minecraft.core.Holder;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.jetbrains.annotations.Nullable;
import terrablender.api.Region;
import terrablender.worldgen.IExtendedParameterList;
import terrablender.worldgen.noise.AreaContext;
import terrablender.worldgen.noise.InitialLayer;

/**
 * The TerraBlender regions of a cube. Each region has the biomes of one mod. TerraBlender spreads them over a flat map of
 * storage x and z, so on a cube a region ended at an edge. Here the regions are the cells of a 3D pattern that the cube
 * surface cuts, so that a region goes on over an edge.
 */
public final class CubeRegions implements CubeClimate.Finder {
	/** The rows of zoom that TerraBlender always has: a region of its first map is this many times two blocks wide. */
	private static final int BASE_ZOOMS = 6;
	/** A cell is no wider than this share of the cube, so that a small cube also has the biomes of several mods. */
	private static final double MAX_CELL_SHARE = 0.75;
	private static final int MIN_CELL = 48;
	private static final int BORDER_OCTAVE = -5;
	/** How far the noise bends the border of a region, as a share of the width of a cell. */
	private static final double BORDER_SHARE = 0.12;

	private final IExtendedParameterList<Holder<Biome>> biomes;
	private final InitialLayer regions;
	private final SeamLayout layout;
	private final long seed;
	private final int cell;
	private final NormalNoise border;
	/** Threads share it. The entry does not change, so a race only finds a region again. */
	private volatile @Nullable Last last;

	private record Last(double x, double y, double z, int region) {}

	public CubeRegions(IExtendedParameterList<Holder<Biome>> biomes, InitialLayer regions, int zooms, SeamLayout layout, long seed) {
		this.biomes = biomes;
		this.regions = regions;
		this.layout = layout;
		this.seed = seed;
		this.cell = Mth.clamp((int) (2 * layout.radius * MAX_CELL_SHARE), MIN_CELL, 1 << Math.min(zooms + BASE_ZOOMS, 24));
		this.border = NormalNoise.create(RandomSource.create(seed ^ 0x726567696F6EL), BORDER_OCTAVE, 1.0, 1.0);
	}

	@Override
	public Holder<Biome> find(Climate.TargetPoint target, int x, int y, int z) {
		Holder<Biome> biome = this.search(this.regionAt(x, y, z), target);
		// A mod leaves the parts of the climate that it has no biome for to the first region, which has those of vanilla.
		return biome.is(Region.DEFERRED_PLACEHOLDER) ? this.search(0, target) : biome;
	}

	@SuppressWarnings("unchecked")
	private Holder<Biome> search(int region, Climate.TargetPoint target) {
		return (Holder<Biome>) this.biomes.getTree(region).search(target, Climate.RTree.Node::distance);
	}

	/** The region at a cube position, by the point of the cube surface over it, so that a column has one region. */
	public int regionAt(int x, int y, int z) {
		double[] surface = new double[3];
		CubePlanetMath.roundedCubeSurfacePoint(x, y - this.layout.centerY, z, this.layout.radius, this.layout.edgeRounding(), surface);
		Last known = this.last;
		if (known != null && known.x == surface[0] && known.y == surface[1] && known.z == surface[2]) {
			return known.region;
		}
		int region = this.nearestCell(surface[0], surface[1], surface[2]);
		this.last = new Last(surface[0], surface[1], surface[2], region);
		return region;
	}

	private int nearestCell(double x, double y, double z) {
		double bend = this.cell * BORDER_SHARE;
		double px = x + bend * this.border.getValue(x, y, z);
		double py = y + bend * this.border.getValue(y, z, x);
		double pz = z + bend * this.border.getValue(z, x, y);
		int cellX = Mth.floor(px / this.cell);
		int cellY = Mth.floor(py / this.cell);
		int cellZ = Mth.floor(pz / this.cell);
		double best = Double.MAX_VALUE;
		int bestX = 0;
		int bestY = 0;
		int bestZ = 0;
		for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
			for (int cy = cellY - 1; cy <= cellY + 1; cy++) {
				for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
					long hash = Mth.getSeed(cx, cy, cz) ^ this.seed;
					double dx = (cx + share(hash)) * this.cell - px;
					double dy = (cy + share(hash + 1)) * this.cell - py;
					double dz = (cz + share(hash + 2)) * this.cell - pz;
					double distance = dx * dx + dy * dy + dz * dz;
					if (distance < best) {
						best = distance;
						bestX = cx;
						bestY = cy;
						bestZ = cz;
					}
				}
			}
		}
		// The first layer of TerraBlender draws a region by its weight, from the random numbers of the context.
		AreaContext random = new AreaContext(1, this.seed, bestY);
		random.initRandom(bestX, bestZ);
		return this.regions.apply(random, bestX, bestZ);
	}

	/** A number from 0 to 1 for a hash. */
	private static double share(long hash) {
		long mixed = (hash ^ hash >>> 30) * 0xBF58476D1CE4E5B9L;
		mixed = (mixed ^ mixed >>> 27) * 0x94D049BB133111EBL;
		return ((mixed ^ mixed >>> 31) >>> 11) * 0x1.0p-53;
	}
}

package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.core.CoreCavern;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.jspecify.annotations.Nullable;

/**
 * The sea of a cube. The level of a column follows the rounded cube, and near the edges the sea takes the place of the
 * stone barriers and of the low water of the aquifers. {@code NoiseChunkMixin} puts {@link #around} about the aquifer
 * of every chunk that gets this picker.
 *
 * @param seaLevel the flat sea level of the generator settings
 */
public record SeamFluidPicker(SeamLayout layout, Aquifer.FluidStatus lava, int lavaBelow, int seaLevel, BlockState fluid)
	implements Aquifer.FluidPicker {
	private static final int SEA_BARRIER_RANGE = 24;
	private static final int SEA_SURFACE_DEPTH = 8;
	/** The width of an aquifer cell along the face. */
	private static final int AQUIFER_CELL_WIDTH = 16;

	@Override
	public Aquifer.FluidStatus computeFluid(int x, int y, int z) {
		if (y < this.lavaBelow) {
			if (this.lava != null) {
				return this.lava;
			}
			// The overworld has lava only as a sea over the bedrock cube. The rest of the deep has the water rule.
			if (this.inLavaSea(x, y, z)) {
				int surface = this.layout.centerY + this.layout.innerBedrockRadius + CoreCavern.BEDROCK_TOP + CoreCavern.LAVA_SEA_HEIGHT + 1;
				return new Aquifer.FluidStatus(surface, Blocks.LAVA.defaultBlockState());
			}
		}
		return new Aquifer.FluidStatus(this.layout.seaLevelAt(x, z, this.seaLevel), this.fluid);
	}

	/**
	 * The aquifer asks for an update where its own water can flow. It does not know the sea that replaces its blocks, so
	 * that sea asks too. It also does not know the caves of the next face, so all fluid at the diagonal asks. Without the
	 * update, water hung over the caves beside it until a block next to it changed.
	 */
	public Aquifer around(Aquifer aquifer) {
		return new Aquifer() {
			private boolean canFlow;

			@Override
			public @Nullable BlockState computeSubstance(DensityFunction.FunctionContext context, double density) {
				BlockState state = aquifer.computeSubstance(context, density);
				BlockState sea = SeamFluidPicker.this.sea(context, density, state);
				this.canFlow = sea != state || sea != null && !sea.isAir()
					&& SeamFluidPicker.this.layout.nearDiagonal(context.blockX(), context.blockY(), context.blockZ(), 2);
				return sea;
			}

			@Override
			public boolean shouldScheduleFluidUpdate() {
				return this.canFlow || aquifer.shouldScheduleFluidUpdate();
			}
		};
	}

	/**
	 * Where the sea bends over a rounded edge, its level drops from column to column, but the aquifer takes the level
	 * once per aquifer cell. The sea was then flat over each cell, with cliffs of water and pockets of air between
	 * cells. It also built a stone barrier between the water of one cell and the air of the next. In the rounded band,
	 * the open space near the sea surface takes the sea of its own column. A barrier near the sea also turns to sea up
	 * to one aquifer cell in from the band. A null state is stone.
	 */
	private @Nullable BlockState sea(DensityFunction.FunctionContext context, double density, @Nullable BlockState state) {
		int x = context.blockX();
		int y = context.blockY();
		int z = context.blockZ();
		if (density > 0.0) {
			return state;
		}
		if (!this.layout.nether) {
			BlockState shore = this.lavaShore(x, y, z, state);
			if (shore != state) {
				return shore;
			}
		}
		if (state != null && state.is(Blocks.LAVA) || !this.layout.nearEdge(x, z, this.layout.edgeRounding() + AQUIFER_CELL_WIDTH)) {
			return state;
		}
		Aquifer.FluidStatus sea = this.computeFluid(x, y, z);
		if (state == null) {
			return Math.abs(y - this.layout.seaLevelAt(x, z, this.seaLevel)) <= SEA_BARRIER_RANGE ? sea.at(y) : state;
		}
		// Above the flat sea level and deeper than the surface layer, the aquifer keeps its own water and dry caves.
		return y >= this.layout.seaLevelAt(x, z, this.seaLevel) - SEA_SURFACE_DEPTH && y < this.seaLevel ? sea.at(y) : state;
	}

	/** The edge of the lava sea wanders this far in and out along the face. */
	private static final float LAVA_SHORE_WOBBLE = 12.0F;

	/** Blocks along the face per turn of the shore wobble. */
	private static final float LAVA_SHORE_WAVELENGTH = 96.0F;

	/** The bank under the lava climbs from the floor to over the lava over this many blocks. */
	private static final float LAVA_SHORE_RAMP_IN = 16.0F;

	/** Past the shore, the bank goes down to the floor again over this many blocks, short of the edge of the cube. */
	private static final float LAVA_SHORE_RAMP_OUT = 20.0F;

	private static final SimplexNoise LAVA_SHORE_NOISE = new SimplexNoise(RandomSource.create(0x1A7A5EAL));

	/**
	 * True for the cube position of a storage position that lies over the face of the bedrock cube up to
	 * {@link CoreCavern#LAVA_SEA_HEIGHT}, inside the shore, see {@link #pastShore}.
	 */
	private boolean inLavaSea(int x, int y, int z) {
		SeamLayout layout = this.layout;
		int[] cube = new int[3];
		layout.toCube(layout.faceIndexAt(x), x, y, z, cube);
		int half = layout.innerBedrockRadius + CoreCavern.BEDROCK_TOP;
		return top(cube, layout.centerY) - half <= CoreCavern.LAVA_SEA_HEIGHT && pastShore(cube, layout.centerY, half) <= 0.0F;
	}

	/** The distance of a cube position from the center along its largest axis. */
	private static int top(int[] cube, int centerY) {
		return Math.max(Math.abs(cube[0]), Math.max(Math.abs(cube[1] - centerY), Math.abs(cube[2])));
	}

	/**
	 * How far a cube position lies past the shore of the lava sea, toward the nearest edge of the face of the bedrock
	 * cube. The nearest edge is across the larger of the two cube axes that are not the face axis. The shore lies about
	 * {@link CoreCavern#LAVA_SEA_EDGE_MARGIN} in from the edges and wanders, so that it does not run as a straight line across an
	 * open cave of a large cube. The wobble reads the position on the bedrock cube, so two faces that see one position
	 * agree, and the height above the floor does not tilt the shore.
	 */
	private static float pastShore(int[] cube, int centerY, int half) {
		int a = Math.abs(cube[0]);
		int b = Math.abs(cube[1] - centerY);
		int c = Math.abs(cube[2]);
		int largest = Math.max(a, Math.max(b, c));
		int across = a + b + c - largest - Math.min(a, Math.min(b, c));
		double k = (double) half / Math.max(1, largest) / LAVA_SHORE_WAVELENGTH;
		float wobble = (float) LAVA_SHORE_NOISE.getValue(cube[0] * k, (cube[1] - centerY) * k, cube[2] * k) * LAVA_SHORE_WOBBLE;
		return across - (half - CoreCavern.LAVA_SEA_EDGE_MARGIN) + wobble;
	}

	/**
	 * The lava sea is decided once per aquifer cell, so it stopped on the cell lines near its edge, as straight walls of
	 * lava with no bank in front of them. A bank of stone now rises under the lava to over its surface at the shore and
	 * goes down again behind it, where open caves reach the floor of the core. Lava of a cell that reaches past the
	 * shore turns to air. Returns null for the bank, air for cut lava, or the state of the aquifer.
	 */
	private @Nullable BlockState lavaShore(int x, int y, int z, @Nullable BlockState state) {
		SeamLayout layout = this.layout;
		int half = layout.innerBedrockRadius + CoreCavern.BEDROCK_TOP;
		// The face axis of the storage frame is Y, so a block higher than this lies over the band in every frame.
		if (y - layout.centerY > half + CoreCavern.LAVA_SEA_HEIGHT + 1 || half <= CoreCavern.LAVA_SEA_EDGE_MARGIN) {
			return state;
		}
		int[] cube = new int[3];
		layout.toCube(layout.faceIndexAt(x), x, y, z, cube);
		int height = top(cube, layout.centerY) - half;
		if (height < 1 || height > CoreCavern.LAVA_SEA_HEIGHT + 1) {
			return state;
		}
		float past = pastShore(cube, layout.centerY, half);
		float crest = CoreCavern.LAVA_SEA_HEIGHT + 1;
		float bank = past <= 0.0F ? crest * (1.0F + past / LAVA_SHORE_RAMP_IN) : crest * (1.0F - past / LAVA_SHORE_RAMP_OUT);
		if (height <= bank) {
			return null;
		}
		return past > 0.0F && state != null && state.is(Blocks.LAVA) ? Blocks.AIR.defaultBlockState() : state;
	}
}

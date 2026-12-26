package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.block.Blocks;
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
		if (this.lava != null && y < this.lavaBelow) {
			return this.lava;
		}
		return new Aquifer.FluidStatus(this.layout.seaLevelAt(x, z, this.seaLevel), this.fluid);
	}

	public Aquifer around(Aquifer aquifer) {
		return new Aquifer() {
			@Override
			public @Nullable BlockState computeSubstance(DensityFunction.FunctionContext context, double density) {
				return SeamFluidPicker.this.sea(context, density, aquifer.computeSubstance(context, density));
			}

			@Override
			public boolean shouldScheduleFluidUpdate() {
				return aquifer.shouldScheduleFluidUpdate();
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
		if (density > 0.0 || state != null && state.is(Blocks.LAVA)
			|| !this.layout.nearEdge(x, z, this.layout.edgeRounding() + AQUIFER_CELL_WIDTH)) {
			return state;
		}
		Aquifer.FluidStatus sea = this.computeFluid(x, y, z);
		if (state == null) {
			return Math.abs(y - this.layout.seaLevelAt(x, z, this.seaLevel)) <= SEA_BARRIER_RANGE ? sea.at(y) : state;
		}
		// Above the flat sea level and deeper than the surface layer, the aquifer keeps its own water and dry caves.
		return y >= this.layout.seaLevelAt(x, z, this.seaLevel) - SEA_SURFACE_DEPTH && y < this.seaLevel ? sea.at(y) : state;
	}
}

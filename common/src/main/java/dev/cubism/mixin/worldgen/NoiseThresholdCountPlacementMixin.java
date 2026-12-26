package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraft.world.level.levelgen.placement.NoiseThresholdCountPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementContext;
import net.minecraft.world.level.levelgen.placement.RepeatingPlacement;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Patches of flowers and grass read their noise at the cube surface point over the chunk, as coral reefs do. */
@Mixin(NoiseThresholdCountPlacement.class)
public abstract class NoiseThresholdCountPlacementMixin extends RepeatingPlacement {
	/** The noise scale of vanilla. */
	private static final double CUBISM$FACTOR = 200.0;

	/** The count noise of vanilla is 2D. A cube needs a 3D one, so that the count is whole across an edge. */
	@Unique
	private static final SimplexNoise CUBISM$NOISE = new SimplexNoise(RandomSource.create(2345L));

	@Shadow
	@Final
	private double noiseLevel;

	@Shadow
	@Final
	private int belowNoise;

	@Shadow
	@Final
	private int aboveNoise;

	@Shadow
	protected abstract int count(RandomSource random, BlockPos pos);

	@Unique
	private int cubism$vanillaCount(RandomSource random, BlockPos pos) {
		return this.count(random, pos);
	}

	@Override
	public Stream<BlockPos> getPositions(PlacementContext context, RandomSource random, BlockPos origin) {
		SeamLayout layout = SeamLayout.of(context.getLevel().getLevel());
		int count = layout == null || !layout.inRegion(origin.getX(), origin.getZ()) ? this.cubism$vanillaCount(random, origin) : this.cubism$count(layout, origin);
		return IntStream.range(0, count).mapToObj(i -> origin);
	}

	private int cubism$count(SeamLayout layout, BlockPos origin) {
		double[] surface = new double[3];
		layout.surfacePoint(origin.getX(), origin.getZ(), surface);
		double noise = CUBISM$NOISE.getValue(surface[0] / CUBISM$FACTOR, surface[1] / CUBISM$FACTOR, surface[2] / CUBISM$FACTOR);
		return noise < this.noiseLevel ? this.belowNoise : this.aboveNoise;
	}
}

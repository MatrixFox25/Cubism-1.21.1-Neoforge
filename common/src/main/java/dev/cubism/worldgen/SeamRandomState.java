package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;

/** Added to {@link net.minecraft.world.level.levelgen.RandomState} so that its router and climate work in seam storage. */
public interface SeamRandomState {
	void cubism$enableSeams(SeamLayout layout, NoiseGeneratorSettings settings, CubeSettings cube, long seed);
}

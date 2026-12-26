package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeDensityFunctions;
import dev.cubism.worldgen.SeamRandomState;
import dev.cubism.worldgen.CubeSettings;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(RandomState.class)
public abstract class RandomStateMixin implements SeamRandomState {
	@Shadow @Final @Mutable private NoiseRouter router;
	@Shadow @Final @Mutable private Climate.Sampler sampler;

	@Override
	public void cubism$enableSeams(SeamLayout layout, NoiseGeneratorSettings settings, CubeSettings cube, long seed) {
		this.router = CubeDensityFunctions.onCube(this.router, layout, cube, seed);
		// As the constructor makes it: the climate sampler reads the router without the caches of a chunk.
		DensityFunction.Visitor noCaches = function -> switch (function) {
			case DensityFunctions.HolderHolder holder -> holder.function().value();
			case DensityFunctions.Marker marker -> marker.wrapped();
			default -> function;
		};
		this.sampler = new Climate.Sampler(
			this.router.temperature().mapAll(noCaches),
			this.router.vegetation().mapAll(noCaches),
			this.router.continents().mapAll(noCaches),
			this.router.erosion().mapAll(noCaches),
			this.router.depth().mapAll(noCaches),
			this.router.ridges().mapAll(noCaches),
			settings.spawnTarget()
		);
	}
}

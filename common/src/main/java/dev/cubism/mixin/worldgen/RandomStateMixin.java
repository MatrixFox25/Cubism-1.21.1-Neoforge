package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeDensityFunctions;
import dev.cubism.worldgen.SeamRandomState;
import dev.cubism.worldgen.CubeSettings;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The priority is under that of C2ME, so that its functions compile after {@link #cubism$keepPlain}. */
@Mixin(value = RandomState.class, priority = 800)
public abstract class RandomStateMixin implements SeamRandomState {
	@Shadow @Final @Mutable private NoiseRouter router;
	@Shadow @Final private Climate.Sampler sampler;
	@Unique private NoiseRouter cubism$plain;

	/** C2ME compiles the functions of the router to classes at the end of the constructor. Those classes take no function of the cube. */
	@Inject(method = "<init>", at = @At("RETURN"))
	private void cubism$keepPlain(CallbackInfo ci) {
		this.cubism$plain = this.router;
	}

	@Override
	public void cubism$enableSeams(SeamLayout layout, CubeSettings cube, long seed) {
		this.router = CubeDensityFunctions.onCube(this.cubism$plain, layout, cube, seed);
		// As the constructor makes it: the climate sampler reads the router without the caches of a chunk.
		DensityFunction.Visitor noCaches = function -> switch (function) {
			case DensityFunctions.HolderHolder holder -> holder.function().value();
			case DensityFunctions.Marker marker -> marker.wrapped();
			default -> function;
		};
		ClimateSamplerAccessor climate = (ClimateSamplerAccessor) (Object) this.sampler;
		climate.cubism$temperature(this.router.temperature().mapAll(noCaches));
		climate.cubism$humidity(this.router.vegetation().mapAll(noCaches));
		climate.cubism$continentalness(this.router.continents().mapAll(noCaches));
		climate.cubism$erosion(this.router.erosion().mapAll(noCaches));
		climate.cubism$depth(this.router.depth().mapAll(noCaches));
		climate.cubism$weirdness(this.router.ridges().mapAll(noCaches));
	}
}

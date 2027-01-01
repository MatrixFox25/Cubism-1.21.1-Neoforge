package dev.cubism.mixin.worldgen;

import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Sets the functions of a sampler in place. Fabric API keeps the seed of the world in the sampler, and a new one would lack it. */
@Mixin(Climate.Sampler.class)
public interface ClimateSamplerAccessor {
	@Mutable
	@Accessor("temperature")
	void cubism$temperature(DensityFunction function);

	@Mutable
	@Accessor("humidity")
	void cubism$humidity(DensityFunction function);

	@Mutable
	@Accessor("continentalness")
	void cubism$continentalness(DensityFunction function);

	@Mutable
	@Accessor("erosion")
	void cubism$erosion(DensityFunction function);

	@Mutable
	@Accessor("depth")
	void cubism$depth(DensityFunction function);

	@Mutable
	@Accessor("weirdness")
	void cubism$weirdness(DensityFunction function);
}

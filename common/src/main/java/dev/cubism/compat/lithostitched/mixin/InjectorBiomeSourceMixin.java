package dev.cubism.compat.lithostitched.mixin;

import dev.cubism.compat.lithostitched.CubeFunctionWrapper;
import dev.cubism.worldgen.CubeClimate;
import dev.worldgen.lithostitched.api.worldgen.biomeinjector.BiomeInjector;
import dev.worldgen.lithostitched.impl.worldgen.biomeinjector.internal.InjectorBiomeSource;
import dev.worldgen.lithostitched.impl.worldgen.biomeinjector.region.RegionManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;
import java.util.Map;

/**
 * Lithostitched wraps the biome source of a level, and changes the biomes by functions of the position. Those read the
 * storage position, so a biome of a mod such as Terralith ended at an edge.
 */
@Mixin(value = InjectorBiomeSource.class, remap = false)
public abstract class InjectorBiomeSourceMixin implements CubeClimate.Wrapper {
	@Shadow
	@Final
	private Map<?, List<BiomeInjector>> injectorsByType;

	@Shadow
	private RegionManager regionManager;

	@Shadow
	public abstract BiomeSource rootDelegate();

	@Override
	public BiomeSource cubism$wrapped() {
		return this.rootDelegate();
	}

	@Override
	public void cubism$onCube(DensityFunction.Visitor visitor) {
		CubeFunctionWrapper wrapper = new CubeFunctionWrapper(visitor);
		this.injectorsByType.values().forEach(injectors -> injectors.forEach(injector -> injector.mapAll(wrapper)));
		if (this.regionManager != null) {
			RegionManagerAccessor regions = (RegionManagerAccessor) this.regionManager;
			regions.cubism$setRegionFunction(regions.cubism$regionFunction().map(function -> function.mapAll(wrapper)));
		}
	}
}

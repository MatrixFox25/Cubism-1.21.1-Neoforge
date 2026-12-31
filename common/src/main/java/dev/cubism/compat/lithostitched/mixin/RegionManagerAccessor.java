package dev.cubism.compat.lithostitched.mixin;

import dev.worldgen.lithostitched.impl.worldgen.biomeinjector.region.RegionManager;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Optional;

@Mixin(value = RegionManager.class, remap = false)
public interface RegionManagerAccessor {
	@Accessor("regionFunction")
	Optional<DensityFunction> cubism$regionFunction();

	@Mutable
	@Accessor("regionFunction")
	void cubism$setRegionFunction(Optional<DensityFunction> function);
}

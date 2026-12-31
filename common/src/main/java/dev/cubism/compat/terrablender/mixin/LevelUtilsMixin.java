package dev.cubism.compat.terrablender.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.terrablender.CubeRegions;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeClimate;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import terrablender.api.RegionType;
import terrablender.core.TerraBlender;
import terrablender.util.LevelUtils;
import terrablender.worldgen.IExtendedParameterList;
import terrablender.worldgen.noise.InitialLayer;
import terrablender.worldgen.noise.LayeredNoiseUtil;

/** TerraBlender prepares the levels before the server makes them, so the cube takes its regions when it has a layout. */
@Mixin(value = LevelUtils.class, remap = false)
public abstract class LevelUtilsMixin {
	@WrapOperation(
		method = "initializeBiomes",
		at = @At(value = "INVOKE", target = "Lterrablender/worldgen/IExtendedParameterList;initializeForTerraBlender(Lnet/minecraft/core/RegistryAccess;Lterrablender/api/RegionType;J)V")
	)
	private static void cubism$regionsOfTheCube(
		IExtendedParameterList<?> parameters, RegistryAccess registries, RegionType type, long seed, Operation<Void> original,
		@Local(argsOnly = true) ChunkGenerator generator, @Local MultiNoiseBiomeSource biomes
	) {
		original.call(parameters, registries, type, seed);
		if (generator instanceof NoiseBasedChunkGenerator noise && SeamLayout.isSeam(noise)) {
			InitialLayer regions = LayeredNoiseUtil.initialUniqueness(registries, type);
			int zooms = type == RegionType.NETHER ? TerraBlender.CONFIG.netherRegionSize : TerraBlender.CONFIG.overworldRegionSize;
			((CubeClimate.Source) biomes).cubism$setFinder((list, layout) -> cubism$regions(list, regions, zooms, layout, seed));
		}
	}

	@SuppressWarnings("unchecked")
	private static CubeRegions cubism$regions(Climate.ParameterList<Holder<Biome>> biomes, InitialLayer regions, int zooms, SeamLayout layout, long seed) {
		return new CubeRegions((IExtendedParameterList<Holder<Biome>>) (Object) biomes, regions, zooms, layout, seed);
	}
}

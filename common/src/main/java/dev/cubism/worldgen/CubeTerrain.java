package dev.cubism.worldgen;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;

import java.util.HashMap;
import java.util.Map;

/**
 * Gives the cube the terrain of the installed mods and data packs. They change the noise settings of vanilla, or the
 * whole dimension, and the cube has settings of its own, so without this a terrain mod did nothing on a cube.
 */
public final class CubeTerrain {
	/** The Nether of vanilla has a dimension type of this height, and a cave can be no higher. */
	private static final int MAX_CAVE_HEIGHT = 256;
	private static final int MIN_CAVE_HEIGHT = 64;

	private CubeTerrain() {}

	/** Implemented on the noise settings by a mixin. The settings are a record, and mods hold the object, so it stays. */
	public interface Follower {
		/** Takes everything but the height of the terrain, which the cube needs, from {@code source}. */
		void cubism$follow(NoiseGeneratorSettings source, NoiseSettings noise);
	}

	/** Called when the settings are loaded, before any mod changes the settings of the levels. */
	public static void followVanilla(Registry<NoiseGeneratorSettings> settings) {
		NoiseGeneratorSettings overworld = settings.get(NoiseGeneratorSettings.OVERWORLD);
		NoiseGeneratorSettings nether = settings.get(NoiseGeneratorSettings.NETHER);
		NoiseGeneratorSettings seam = settings.get(CubismMod.SEAM_SETTINGS);
		NoiseGeneratorSettings netherSeam = settings.get(CubismMod.NETHER_SEAM_SETTINGS);
		if (overworld != null && seam != null) {
			follow(seam, overworld, false);
		}
		if (nether != null && netherSeam != null) {
			follow(netherSeam, nether, true);
		}
	}

	private static void follow(NoiseGeneratorSettings cube, NoiseGeneratorSettings source, boolean nether) {
		NoiseSettings own = cube.noiseSettings();
		NoiseSettings noise = source.noiseSettings();
		int height = own.height();
		if (nether) {
			// The roof of the Nether is in its density, so the cave is as high as the settings say.
			if (noise.minY() != 0 || noise.height() < MIN_CAVE_HEIGHT || noise.height() > MAX_CAVE_HEIGHT) {
				CubismMod.LOGGER.warn("The cube Nether keeps the terrain of vanilla: the installed terrain goes from Y {} to {}, and the cube needs one from 0 to {} at most",
					noise.minY(), noise.minY() + noise.height(), MAX_CAVE_HEIGHT);
				return;
			}
			height = noise.height();
		}
		((Follower) (Object) cube).cubism$follow(source, new NoiseSettings(own.minY(), height, noise.noiseSizeHorizontal(), noise.noiseSizeVertical()));
	}

	/**
	 * The dimensions of the data packs, for a world with the dimensions {@code own}. A data pack can replace the overworld
	 * or the Nether, which took the cube away. When the world has a cube there, the cube stays and takes the biomes and
	 * the terrain of the data pack.
	 */
	public static Registry<LevelStem> keepCubes(Registry<LevelStem> packs, Map<ResourceKey<LevelStem>, LevelStem> own) {
		Map<ResourceKey<LevelStem>, LevelStem> cubes = new HashMap<>();
		own.forEach((key, stem) -> {
			LevelStem pack = packs.get(key);
			if (pack != null && stem.generator() instanceof NoiseBasedChunkGenerator cube && SeamLayout.isSeam(cube)
				&& pack.generator() instanceof NoiseBasedChunkGenerator other && !SeamLayout.isSeam(other)) {
				follow(cube.generatorSettings().value(), other.generatorSettings().value(), SeamLayout.isNether(cube));
				NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(other.getBiomeSource(), cube.generatorSettings());
				((CubeSettings.Holder) (Object) generator).cubism$setSettings(((CubeSettings.Holder) (Object) cube).cubism$settings());
				cubes.put(key, new LevelStem(stem.type(), generator));
				CubismMod.LOGGER.info("The cube of {} takes the biomes and the terrain that a data pack gives the dimension", key.location());
			}
		});
		if (cubes.isEmpty()) {
			return packs;
		}
		MappedRegistry<LevelStem> result = new MappedRegistry<>(Registries.LEVEL_STEM, packs.registryLifecycle());
		for (Holder.Reference<LevelStem> stem : packs.holders().toList()) {
			result.register(stem.key(), cubes.getOrDefault(stem.key(), stem.value()), packs.registrationInfo(stem.key()).orElseThrow());
		}
		return result.freeze();
	}
}

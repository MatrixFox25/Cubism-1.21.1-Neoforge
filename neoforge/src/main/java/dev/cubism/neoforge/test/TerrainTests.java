package dev.cubism.neoforge.test;

import com.mojang.serialization.Lifecycle;
import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeDensityFunctions;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.CubeTerrain;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.Map;

/** How the cube takes the terrain and the dimensions of other mods, without any of them installed. */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class TerrainTests {
	private static NoiseGeneratorSettings settings(GameTestHelper helper, ResourceKey<NoiseGeneratorSettings> key) {
		return helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE_SETTINGS).getOrThrow(key);
	}

	/** A terrain mod replaces the settings of vanilla, so the cube must read those, and keep only its own height. */
	@GameTest(template = "empty")
	public static void cubeFollowsVanillaSettings(GameTestHelper helper) {
		NoiseGeneratorSettings vanilla = settings(helper, NoiseGeneratorSettings.OVERWORLD);
		NoiseGeneratorSettings cube = settings(helper, CubismMod.SEAM_SETTINGS);
		helper.assertTrue(cube.noiseRouter() == vanilla.noiseRouter(), "the cube has a noise router of its own");
		helper.assertTrue(cube.noiseSettings().minY() == -512 && cube.noiseSettings().height() == 832, "the cube lost its height: " + cube.noiseSettings());
		NoiseGeneratorSettings nether = settings(helper, NoiseGeneratorSettings.NETHER);
		NoiseGeneratorSettings cubeNether = settings(helper, CubismMod.NETHER_SEAM_SETTINGS);
		helper.assertTrue(cubeNether.noiseRouter() == nether.noiseRouter(), "the cube Nether has a noise router of its own");
		helper.assertTrue(cubeNether.noiseSettings().equals(nether.noiseSettings()), "the cave of the cube Nether has another height");
		helper.succeed();
	}

	/** A data pack that brings a Nether of its own must not take the cube away. */
	@GameTest(template = "empty")
	public static void dataPackDimensionKeepsCube(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		LevelStem own = registries.registryOrThrow(Registries.LEVEL_STEM).getOrThrow(LevelStem.OVERWORLD);
		NoiseBasedChunkGenerator cube = (NoiseBasedChunkGenerator) own.generator();
		FixedBiomeSource desert = new FixedBiomeSource(registries.registryOrThrow(Registries.BIOME).getHolderOrThrow(Biomes.DESERT));
		Holder<NoiseGeneratorSettings> vanilla = registries.registryOrThrow(Registries.NOISE_SETTINGS).getHolderOrThrow(NoiseGeneratorSettings.OVERWORLD);
		MappedRegistry<LevelStem> pack = new MappedRegistry<>(Registries.LEVEL_STEM, Lifecycle.stable());
		pack.register(LevelStem.OVERWORLD, new LevelStem(own.type(), new NoiseBasedChunkGenerator(desert, vanilla)), RegistrationInfo.BUILT_IN);
		pack.register(LevelStem.END, registries.registryOrThrow(Registries.LEVEL_STEM).getOrThrow(LevelStem.END), RegistrationInfo.BUILT_IN);
		Registry<LevelStem> kept = CubeTerrain.keepCubes(pack.freeze(), Map.of(LevelStem.OVERWORLD, own));
		NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) kept.getOrThrow(LevelStem.OVERWORLD).generator();
		helper.assertTrue(SeamLayout.isSeam(generator), "the data pack took the cube away");
		helper.assertTrue(CubeSettings.of(generator).equals(CubeSettings.of(cube)), "the cube lost its settings");
		helper.assertTrue(generator.getBiomeSource() == desert, "the biomes of the data pack are missing");
		helper.assertTrue(kept.getOrThrow(LevelStem.END) == pack.get(LevelStem.END), "a dimension without a cube changed");
		helper.succeed();
	}

	/** No noise of vanilla is shifted and 3D, but data packs have them, and they stopped the server. */
	@GameTest(template = "empty")
	public static void shifted3dNoiseMeetsAtEdges(GameTestHelper helper) {
		SeamLayout layout = SeamLayout.of(helper.getLevel());
		var noises = helper.getLevel().registryAccess().registryOrThrow(Registries.NOISE);
		var parameters = noises.getHolderOrThrow(Noises.GRAVEL);
		DensityFunction.NoiseHolder noise = new DensityFunction.NoiseHolder(parameters, NormalNoise.create(RandomSource.create(1), parameters.value()));
		DensityFunction shift = new DensityFunctions.ShiftA(noise);
		DensityFunction cube = new DensityFunctions.ShiftedNoise(shift, DensityFunctions.zero(), shift, 0.5, 0.25, noise)
			.mapAll(CubeDensityFunctions.visitor(layout, CubeSettings.DEFAULT, 1));
		int up = SeamLayout.indexOf(Direction.UP);
		int east = SeamLayout.indexOf(Direction.EAST);
		int[] storage = new int[3];
		boolean varies = false;
		double before = Double.NaN;
		for (int z = -100; z <= 100; z += 7) {
			double[] values = new double[2];
			for (int face = 0; face < 2; face++) {
				layout.toStorage(face == 0 ? up : east, layout.radius, layout.centerY + layout.radius - 3, z, storage);
				values[face] = cube.compute(new DensityFunction.SinglePointContext(storage[0], storage[1], storage[2]));
			}
			helper.assertTrue(values[0] == values[1], "the faces differ at " + z + ": " + values[0] + " and " + values[1]);
			varies |= before == before && before != values[0];
			before = values[0];
		}
		helper.assertTrue(varies, "the noise is the same everywhere");
		helper.succeed();
	}
}

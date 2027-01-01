package dev.cubism.neoforge.test;

import com.mojang.serialization.Lifecycle;
import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeDensityFunctions;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.CubeTerrain;
import dev.cubism.worldgen.PlanetMap;
import dev.cubism.worldgen.structure.StrongholdPositions;
import dev.cubism.worldgen.structure.StructureKinds;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistrationInfo;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** How the cube takes the terrain, the dimensions and the structures of other mods, without any of them installed. */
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

	/** A structure as mods write them: a type of their own that starts from a template pool. */
	private static final class PoolStructure extends Structure {
		private final Settings settings;

		private record Settings(Holder<StructureTemplatePool> startPool, Optional<Heightmap.Types> projection) {}

		PoolStructure(Settings settings) {
			super(new StructureSettings(HolderSet.direct(), Map.of(), GenerationStep.Decoration.SURFACE_STRUCTURES, TerrainAdjustment.NONE));
			this.settings = settings;
		}

		@Override
		protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
			return Optional.empty();
		}

		@Override
		public StructureType<?> type() {
			return StructureType.IGLOO;
		}
	}

	@GameTest(template = "empty")
	public static void jigsawStructureOfModIsKnown(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		Holder<StructureTemplatePool> pool = registries.registryOrThrow(Registries.TEMPLATE_POOL).holders().findFirst().orElseThrow();
		Structure onGround = new PoolStructure(new PoolStructure.Settings(pool, Optional.of(Heightmap.Types.WORLD_SURFACE_WG)));
		Structure inGround = new PoolStructure(new PoolStructure.Settings(pool, Optional.empty()));
		helper.assertTrue(StructureKinds.isJigsaw(onGround) && StructureKinds.isJigsaw(inGround), "a structure with a template pool is no jigsaw structure");
		helper.assertTrue(StructureKinds.ground(onGround).equals(Optional.of(Heightmap.Types.WORLD_SURFACE_WG)), "the ground of the structure is not found");
		helper.assertTrue(StructureKinds.ground(inGround).isEmpty(), "a structure without a heightmap has a ground");
		for (Structure structure : registries.registryOrThrow(Registries.STRUCTURE)) {
			if (registries.registryOrThrow(Registries.STRUCTURE).getKey(structure).getNamespace().equals("minecraft")) {
				helper.assertTrue(StructureKinds.isJigsaw(structure) == (structure.type() == StructureType.JIGSAW), "wrong kind for " + structure);
			}
		}
		helper.succeed();
	}

	/** Mods spread their strongholds over an endless world and keep them out of some biomes, and a small cube had none. */
	@GameTest(template = "empty")
	public static void strongholdOfModIsGuaranteed(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		Holder<StructureSet> ofMod = spread(structures.getHolderOrThrow(BuiltinStructures.STRONGHOLD));
		Holder<StructureSet> other = spread(structures.getHolderOrThrow(BuiltinStructures.MINESHAFT));
		List<Holder<StructureSet>> placed = StrongholdPositions.place(List.of(ofMod, other));
		helper.assertTrue(placed.get(0).value().placement() instanceof ConcentricRingsStructurePlacement, "the strongholds are still spread");
		helper.assertTrue(placed.get(1) == other, "the placement of another structure changed");

		SeamLayout layout = SeamLayout.of(level);
		ChunkPos chunk = StrongholdPositions.positions(layout, level.getSeed()).getFirst();
		helper.assertTrue(startsInNoBiome(level, BuiltinStructures.STRONGHOLD, chunk), "the biome keeps the stronghold away");
		helper.assertTrue(!startsInNoBiome(level, BuiltinStructures.MINESHAFT, chunk), "another structure ignores the biome");
		helper.succeed();
	}

	private static Holder<StructureSet> spread(Holder<Structure> structure) {
		return Holder.direct(new StructureSet(structure, new RandomSpreadStructurePlacement(85, 50, RandomSpreadType.LINEAR, 1)));
	}

	private static boolean startsInNoBiome(ServerLevel level, ResourceKey<Structure> structure, ChunkPos chunk) {
		var generator = level.getChunkSource().getGenerator();
		return level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(structure).findValidGenerationPoint(new Structure.GenerationContext(
			level.registryAccess(), generator, generator.getBiomeSource(), level.getChunkSource().randomState(), level.getStructureManager(),
			level.getSeed(), chunk, level, biome -> false
		)).isPresent();
	}

	/** A server has no texture for the color of grass, and the planet from space had black land. The colors are those of vanilla. */
	@GameTest(template = "empty")
	public static void landHasAColorOnAServer(GameTestHelper helper) {
		ServerLevel level = helper.getLevel().getServer().overworld();
		PlanetMap.of(level);
		Registry<Biome> biomes = level.registryAccess().registryOrThrow(Registries.BIOME);
		Map<ResourceKey<Biome>, Integer> grass = Map.of(Biomes.PLAINS, 0x91BD59, Biomes.FOREST, 0x79C05A, Biomes.TAIGA, 0x86B783, Biomes.JUNGLE, 0x59C93C,
			Biomes.SAVANNA, 0xBFB755);
		grass.forEach((biome, color) -> {
			int is = biomes.getOrThrow(biome).getGrassColor(0.0, 0.0);
			for (int shift = 0; shift <= 16; shift += 8) {
				helper.assertTrue(Math.abs((is >> shift & 0xFF) - (color >> shift & 0xFF)) <= 2, biome.location() + " has grass of the color " + Integer.toHexString(is));
			}
		});
		helper.succeed();
	}
}

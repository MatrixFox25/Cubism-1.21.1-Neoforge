package dev.cubism.neoforge.test;

import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.SectionPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Holder;
import dev.cubism.worldgen.structure.StartClip;
import dev.cubism.core.CoreBlocks;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.PrimaryLevelData;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.GameType;
import java.lang.reflect.Field;
import java.util.TreeMap;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.Map;
import java.util.LinkedHashMap;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.TicketType;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * The checks of a generated cube, run by {@code ./gradlew :neoforge:runVerifyWorld}: generates every chunk of all six
 * faces, then checks that nothing lies outside a wedge and that the ground meets over all 12 edges, writes a hash of
 * each chunk, and stops the server. Lines of the report start with {@code VERIFY}.
 */
public final class WorldVerifier {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-verify");

	private WorldVerifier() {}

	/** Ticks between the end of the checks and the stop, in which the chunks of the checks unload as in play. */
	private static final int SETTLE_TICKS = 600;
	private static int ticksLeft = -1;

	public static void register() {
		NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
			try {
				verify(event.getServer());
			} catch (Throwable t) {
				LOGGER.error("VERIFY failed with an exception", t);
			}
			ticksLeft = SETTLE_TICKS;
		});
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
			if (ticksLeft > 0 && --ticksLeft == 0) {
				event.getServer().halt(false);
			}
		});
	}

	/**
	 * Makes the generated world ready to look at in a client: creative mode with cheats, so that a player can switch to
	 * spectator and teleport to the edges. The flag for cheats has no setter, and a server has no option for it.
	 */
	private static void openForInspection(MinecraftServer server) throws ReflectiveOperationException {
		server.setDefaultGameType(GameType.CREATIVE);
		Field field = PrimaryLevelData.class.getDeclaredField("settings");
		field.setAccessible(true);
		LevelSettings old = (LevelSettings) field.get(server.getWorldData());
		field.set(server.getWorldData(), new LevelSettings(
			old.levelName(), old.gameType(), old.hardcore(), old.difficulty(), true, old.gameRules(), old.getDataConfiguration()
		));
	}

	private static void verify(MinecraftServer server) throws IOException, ReflectiveOperationException {
		openForInspection(server);
		ServerLevel level = server.overworld();
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null) {
			// A control for the determinism check: the same chunks of a world without a cube, to compare its hashes.
			LOGGER.info("VERIFY the overworld is not a cube, only hashing the chunks that a Tiny cube would use");
			List<String> hashes = new ArrayList<>();
			generate(level, new SeamLayout(24), 192, "control", hashes);
			Files.write(Path.of("verify-hashes.txt"), hashes);
			LOGGER.info("VERIFY done");
			return;
		}
		BlockPos spawn = level.getSharedSpawnPos();
		LOGGER.info("VERIFY column {} to {}, seed {}, radius {}, centerY {}, spawn {} on face {}", level.getMinBuildHeight(), level.getMaxBuildHeight(),
			level.getSeed(), layout.radius, layout.centerY, spawn,
			SeamLayout.FACES[layout.faceIndexAt(spawn.getX())].getName());

		if (Boolean.getBoolean("cubism.verify.locateOnly")) {
			// Loads only the chunks that the searches find, so that a large cube takes seconds.
			locateOverworld(level, layout);
			ServerLevel cubeNether = server.getLevel(Level.NETHER);
			if (cubeNether != null && SeamLayout.of(cubeNether) != null) {
				locateNether(cubeNether, SeamLayout.of(cubeNether));
			}
			LOGGER.info("VERIFY done");
			return;
		}
		agreement(level, layout);
		List<String> hashes = new ArrayList<>();
		long start = System.currentTimeMillis();
		generate(level, layout, layout.radius, "overworld", hashes);
		LOGGER.info("VERIFY overworld generated in {} s", (System.currentTimeMillis() - start) / 1000);
		seams(level, layout);
		Files.write(Path.of("verify-hashes.txt"), hashes);

		ServerLevel nether = server.getLevel(Level.NETHER);
		SeamLayout netherLayout = nether == null ? null : SeamLayout.of(nether);
		if (netherLayout != null) {
			generate(nether, netherLayout, netherLayout.radius, "nether", new ArrayList<>());
			locateNether(nether, netherLayout);
		}
		locateOverworld(level, layout);
		LOGGER.info("VERIFY done");
	}

	/**
	 * The two faces at an edge read one cube. For random cube points near the edges, every function of the noise router
	 * must give the same value from the storage of either face.
	 */
	private static void agreement(ServerLevel level, SeamLayout layout) {
		NoiseRouter router = level.getChunkSource().randomState().router();
		Map<String, DensityFunction> functions = new LinkedHashMap<>();
		functions.put("temperature", router.temperature());
		functions.put("humidity", router.vegetation());
		functions.put("continents", router.continents());
		functions.put("erosion", router.erosion());
		functions.put("depth", router.depth());
		functions.put("ridges", router.ridges());
		functions.put("initialDensity", router.initialDensityWithoutJaggedness());
		functions.put("finalDensity", router.finalDensity());
		functions.put("barrier", router.barrierNoise());
		functions.put("floodedness", router.fluidLevelFloodednessNoise());
		functions.put("spread", router.fluidLevelSpreadNoise());
		functions.put("lava", router.lavaNoise());
		functions.put("veinToggle", router.veinToggle());
		functions.put("veinRidged", router.veinRidged());
		functions.put("veinGap", router.veinGap());
		for (var entry : functions.entrySet()) {
			RandomSource random = RandomSource.create(42);
			double worst = 0;
			for (int i = 0; i < 2000; i++) {
				Direction a = Direction.values()[random.nextInt(6)];
				Direction b = Direction.values()[random.nextInt(6)];
				if (a.getAxis() == b.getAxis()) {
					continue;
				}
				int d = layout.radius + random.nextInt(128) - 80;
				int t = random.nextInt(2 * d) - d;
				int[] cube = new int[3];
				for (Direction.Axis axis : Direction.Axis.values()) {
					int value = axis == a.getAxis() ? a.getAxisDirection().getStep() * d
						: axis == b.getAxis() ? b.getAxisDirection().getStep() * (d - random.nextInt(8)) : t;
					cube[axis.ordinal()] = value + (axis == Direction.Axis.Y ? layout.centerY : 0);
				}
				double[] values = new double[2];
				Direction[] both = {a, b};
				for (int f = 0; f < 2; f++) {
					int[] storage = new int[3];
					layout.toStorage(SeamLayout.indexOf(both[f]), cube[0], cube[1], cube[2], storage);
					values[f] = entry.getValue().compute(new DensityFunction.SinglePointContext(storage[0], storage[1], storage[2]));
				}
				worst = Math.max(worst, Math.abs(values[0] - values[1]));
			}
			LOGGER.info("VERIFY agreement {}: largest difference {}", entry.getKey(), worst);
		}
	}

	/** Generates the chunks of each face, with one chunk of margin, and counts what lies outside the wedges. */
	private static void generate(ServerLevel level, SeamLayout layout, int radius, String name, List<String> hashes) {
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			int centerChunk = layout.offsetX(face) >> 4;
			int reach = (radius + 15) / 16 + 1;
			long outside = 0;
			long blocks = 0;
			Set<String> biomes = new TreeSet<>();
			Map<String, Integer> strays = new TreeMap<>();
			ChunkPos ticket = new ChunkPos(centerChunk, 0);
			Map<String, Integer> starts = new TreeMap<>();
			Map<String, Integer> core = new TreeMap<>();
			level.getChunkSource().addRegionTicket(TicketType.FORCED, ticket, reach + 1, ticket);
			for (int cx = centerChunk - reach; cx < centerChunk + reach; cx++) {
				for (int cz = -reach; cz < reach; cz++) {
					LevelChunk chunk = level.getChunk(cx, cz);
					var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
					chunk.getAllStarts().forEach((structure, structureStart) -> {
						if (structureStart.isValid()) {
							String copy = ((StartClip) (Object) structureStart).cubism$clip() == null ? "" : " (folded copy)";
							starts.merge(structures.getKey(structure).getPath() + copy, 1, Integer::sum);
						}
					});
					long hash = 1;
					for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
						for (int z = 0; z < 16; z++) {
							for (int x = 0; x < 16; x++) {
								BlockState state = chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x, y & 15, z);
								hash = hash * 31 + Block.getId(state);
								if (!state.isAir()) {
									blocks++;
									if (state.is(Blocks.LAVA) && y <= layout.centerY + layout.innerBedrockRadius + 12) {
										core.merge("lava by the core", 1, Integer::sum);
									} else if (state.getBlock() == CoreBlocks.BUDDING_BEDROCK || state.is(Blocks.HEAVY_CORE)) {
										core.merge(name(state), 1, Integer::sum);
									}
									if (!layout.insideWedge(cx * 16 + x, y, cz * 16 + z)) {
										outside++;
										strays.merge(name(state), 1, Integer::sum);
									}
								}
							}
						}
					}
					hashes.add(cx + " " + cz + " " + Long.toHexString(hash));
					BlockPos column = new BlockPos(cx * 16 + 8, 64, cz * 16 + 8);
					if (layout.insideWedge(column.getX(), column.getY(), column.getZ())) {
						chunk.getNoiseBiome(column.getX() >> 2, column.getY() >> 2, column.getZ() >> 2).unwrapKey()
							.ifPresent(key -> biomes.add(key.location().getPath()));
					}
				}
			}
			level.getChunkSource().removeRegionTicket(TicketType.FORCED, ticket, reach + 1, ticket);
			LOGGER.info("VERIFY {} face {}: {} blocks, {} outside the wedge, biomes {}", name, SeamLayout.FACES[face].getName(), blocks, outside, biomes);
			LOGGER.info("VERIFY {} face {} core: {}", name, SeamLayout.FACES[face].getName(), core);
			LOGGER.info("VERIFY {} face {} structure starts: {}", name, SeamLayout.FACES[face].getName(), starts);
			if (!strays.isEmpty()) {
				LOGGER.info("VERIFY {} face {} outside the wedge: {}", name, SeamLayout.FACES[face].getName(), strays);
			}
		}
	}

	private static void locateNether(ServerLevel level, SeamLayout layout) {
		locate(level, layout, "nether", BuiltinStructures.FORTRESS, BuiltinStructures.BASTION_REMNANT, BuiltinStructures.RUINED_PORTAL_NETHER);
	}

	private static void locateOverworld(ServerLevel level, SeamLayout layout) {
		locate(level, layout, "overworld", BuiltinStructures.STRONGHOLD, BuiltinStructures.MINESHAFT, BuiltinStructures.VILLAGE_PLAINS,
			BuiltinStructures.VILLAGE_TAIGA, BuiltinStructures.VILLAGE_SNOWY, BuiltinStructures.VILLAGE_SAVANNA, BuiltinStructures.VILLAGE_DESERT,
			BuiltinStructures.PILLAGER_OUTPOST, BuiltinStructures.SHIPWRECK, BuiltinStructures.OCEAN_RUIN_COLD, BuiltinStructures.OCEAN_RUIN_WARM,
			BuiltinStructures.RUINED_PORTAL_STANDARD, BuiltinStructures.OCEAN_MONUMENT, BuiltinStructures.TRIAL_CHAMBERS,
			BuiltinStructures.ANCIENT_CITY, BuiltinStructures.DESERT_PYRAMID, BuiltinStructures.IGLOO, BuiltinStructures.SWAMP_HUT,
			BuiltinStructures.JUNGLE_TEMPLE, BuiltinStructures.WOODLAND_MANSION);
	}

	/** Searches from spawn as {@code /locate} does, then loads the chunk found and reads the start that stands there. */
	@SafeVarargs
	private static void locate(ServerLevel level, SeamLayout layout, String name, ResourceKey<Structure>... wanted) {
		var structures = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
		BlockPos from = level.dimension() == Level.OVERWORLD ? level.getSharedSpawnPos() : new BlockPos(layout.offsetX(1), 64, 0);
		for (ResourceKey<Structure> key : wanted) {
			long began = System.currentTimeMillis();
			Holder<Structure> holder = structures.getHolderOrThrow(key);
			var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(holder), from, 100, false);
			if (found == null) {
				LOGGER.info("VERIFY {} locate {}: nothing", name, key.location().getPath());
				continue;
			}
			BlockPos pos = found.getFirst();
			ChunkAccess chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			var start = level.structureManager().getStartForStructure(SectionPos.bottomOf(chunk), holder.value(), chunk);
			String there = start == null || !start.isValid() ? "NO START"
				: start.getPieces().size() + " pieces, first " + start.getPieces().getFirst().getBoundingBox();
			LOGGER.info("VERIFY {} locate {}: face {} at {} {}, {} ({} ms)", name, key.location().getPath(),
				SeamLayout.FACES[layout.faceIndexAt(pos.getX())].getName(), pos.getX() - layout.offsetX(layout.faceIndexAt(pos.getX())),
				pos.getZ(), there, System.currentTimeMillis() - began);
		}
	}

	/**
	 * Walks each edge and, at each step, finds the top of the ground in the two columns of cells that touch across the
	 * diagonal, one stored on each face. The same measure between neighbors along the edge, on one face, is the
	 * baseline of how rough the ground is.
	 */
	private static void seams(ServerLevel level, SeamLayout layout) {
		Direction[] faces = Direction.values();
		for (Direction a : faces) {
			for (Direction b : faces) {
				if (a.getAxis() == b.getAxis() || a.ordinal() > b.ordinal()) {
					continue;
				}
				Direction.Axis along = Arrays.stream(Direction.Axis.values())
					.filter(axis -> axis != a.getAxis() && axis != b.getAxis()).findFirst().orElseThrow();
				List<Integer> across = new ArrayList<>();
				List<Integer> baseline = new ArrayList<>();
				int reach = layout.radius - 32;
				int previous = Integer.MIN_VALUE;
				Map<String, Integer> causes = new TreeMap<>();
				for (int t = -reach; t <= reach; t++) {
					int onA = top(level, layout, a, b, along, t);
					int onB = top(level, layout, b, a, along, t);
					across.add(Math.abs(onA - onB));
					if (Math.abs(onA - onB) >= 4) {
						// What the higher side is made of, and what stands at the same place on the lower side.
						Direction high = onA > onB ? a : b;
						Direction low = onA > onB ? b : a;
						int d = Math.max(onA, onB);
						causes.merge(name(at(level, layout, high, low, along, t, d)) + " over " + name(at(level, layout, low, high, along, t, d)),
							1, Integer::sum);
					}
					if (previous != Integer.MIN_VALUE) {
						baseline.add(Math.abs(onA - previous));
					}
					previous = onA;
				}
				LOGGER.info("VERIFY seam {}-{}: step across mean {} p95 {} max {}; along one face mean {} p95 {} max {}",
					a.getName(), b.getName(), mean(across), percentile(across, 95), percentile(across, 100),
					mean(baseline), percentile(baseline, 95), percentile(baseline, 100));
				if (!causes.isEmpty()) {
					LOGGER.info("VERIFY seam {}-{} steps of 4 or more: {}", a.getName(), b.getName(), causes);
				}
			}
		}
	}

	/** The highest distance along the diagonal at which the cell next to it on the side of {@code face} is ground. */
	private static int top(ServerLevel level, SeamLayout layout, Direction face, Direction other, Direction.Axis along, int t) {
		for (int d = layout.radius + 96; d > layout.radius - 96; d--) {
			BlockState state = at(level, layout, face, other, along, t, d);
			if (state.blocksMotion() && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS)) {
				return d;
			}
		}
		return layout.radius - 96;
	}

	/** The block at distance {@code d} along the diagonal, one cell to the side of {@code face}. */
	private static BlockState at(ServerLevel level, SeamLayout layout, Direction face, Direction other, Direction.Axis along, int t, int d) {
		int x = face.getStepX() * d + other.getStepX() * (d - 1) + (along == Direction.Axis.X ? t : 0);
		int y = face.getStepY() * d + other.getStepY() * (d - 1) + (along == Direction.Axis.Y ? t : 0);
		int z = face.getStepZ() * d + other.getStepZ() * (d - 1) + (along == Direction.Axis.Z ? t : 0);
		int[] storage = new int[3];
		layout.toStorage(SeamLayout.indexOf(face), x, y + layout.centerY, z, storage);
		return level.getBlockState(new BlockPos(storage[0], storage[1], storage[2]));
	}

	private static String name(BlockState state) {
		return BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
	}

	private static String mean(List<Integer> values) {
		return String.format("%.2f", values.stream().mapToInt(Integer::intValue).average().orElse(0));
	}

	private static int percentile(List<Integer> values, int percent) {
		List<Integer> sorted = values.stream().sorted().toList();
		return sorted.get(Math.min(sorted.size() - 1, sorted.size() * percent / 100));
	}
}

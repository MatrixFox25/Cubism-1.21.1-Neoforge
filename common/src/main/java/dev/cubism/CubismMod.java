package dev.cubism;

import com.mojang.brigadier.CommandDispatcher;
import dev.cubism.debug.StructureAudit;
import dev.cubism.gravity.GravityLock;
import dev.cubism.core.CoreBlocks;
import dev.cubism.core.CoreCavern;
import dev.cubism.cube.CubePlanetMath;
import dev.cubism.loot.ExtraItemSources;
import dev.cubism.seam.SeamTrackingView;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import java.util.Comparator;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.presets.WorldPreset;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The constants and registrations of the mod. Items, effects and packets return with the phases that port them. */
public final class CubismMod {
	public static final String MOD_ID = "cubism";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Noise settings that make a vanilla noise generator store the cube as six face regions joined by seams. */
	public static final ResourceKey<NoiseGeneratorSettings> SEAM_SETTINGS = ResourceKey.create(
		Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(MOD_ID, "seam")
	);

	/** The vanilla Nether on the faces of a small core, see {@code SeamLayout#nether}. */
	public static final ResourceKey<NoiseGeneratorSettings> NETHER_SEAM_SETTINGS = ResourceKey.create(
		Registries.NOISE_SETTINGS, ResourceLocation.fromNamespaceAndPath(MOD_ID, "seam_nether")
	);

	public static final ResourceKey<WorldPreset> CUBE_PRESET = ResourceKey.create(
		Registries.WORLD_PRESET, ResourceLocation.fromNamespaceAndPath(MOD_ID, "cube")
	);

	/** Keeps seam chunks loaded. It expires unless {@link SeamTrackingView#refreshTickets} runs again within its timeout. */
	public static final TicketType<ChunkPos> SEAM_TICKET = TicketType.create(
		"cubism_seam", Comparator.comparingLong(ChunkPos::toLong), 3 * SeamTrackingView.REFRESH_TICKS);
	/** Runs entities and block ticks in the seam chunks within simulation distance, refreshed like {@link #SEAM_TICKET}. */
	public static final TicketType<ChunkPos> SEAM_SIMULATION_TICKET = TicketType.create(
		"cubism_seam_simulation", Comparator.comparingLong(ChunkPos::toLong), 3 * SeamTrackingView.REFRESH_TICKS);

	/** The type of a cube overworld whose column reaches down to {@code minY}, see {@link CubePlanetMath#columnMinY}. */
	public static ResourceKey<DimensionType> cubeOverworldType(int minY) {
		String name = minY == CubePlanetMath.COLUMN_MIN_Y ? "cube_overworld" : "cube_overworld_" + -minY;
		return ResourceKey.create(Registries.DIMENSION_TYPE, ResourceLocation.fromNamespaceAndPath(MOD_ID, name));
	}

	public static boolean isCubeOverworld(Holder<DimensionType> type) {
		return type.unwrapKey().filter(key -> key.location().getNamespace().equals(MOD_ID) && key.location().getPath().startsWith("cube_overworld")).isPresent();
	}

	/**
	 * NeoForge accepts an entry only in the register event of its registry, so the loader calls this once for each of
	 * them. An item needs its block, and blocks come first.
	 */
	public static void register(ResourceKey<? extends Registry<?>> registry) {
		if (registry.equals(BuiltInRegistries.FEATURE.key())) {
			Registry.register(BuiltInRegistries.FEATURE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "core_cavern"), CoreCavern.INSTANCE);
		} else if (registry.equals(BuiltInRegistries.LOOT_CONDITION_TYPE.key())) {
			ExtraItemSources.register();
		} else if (registry.equals(BuiltInRegistries.ARMOR_MATERIAL.key())) {
			GravityLock.registerArmorMaterials();
		} else if (registry.equals(BuiltInRegistries.MOB_EFFECT.key())) {
			GravityLock.registerEffects();
		} else if (registry.equals(BuiltInRegistries.POTION.key())) {
			GravityLock.registerPotions();
		} else if (registry.equals(BuiltInRegistries.BLOCK.key())) {
			CoreBlocks.registerBlocks();
		} else if (registry.equals(BuiltInRegistries.ITEM.key())) {
			CoreBlocks.registerItems();
			GravityLock.registerItems();
		}
	}

	/** An item that the creative inventory shows after another one of a vanilla tab. */
	public record TabEntry(ResourceKey<CreativeModeTab> tab, Item after, Item item) {}

	/** Vanilla keeps the keys of its tabs private; only NeoForge opens them. */
	private static ResourceKey<CreativeModeTab> vanillaTab(String name) {
		return ResourceKey.create(Registries.CREATIVE_MODE_TAB, ResourceLocation.withDefaultNamespace(name));
	}

	public static List<TabEntry> tabEntries() {
		return List.of(
			new TabEntry(vanillaTab("natural_blocks"), Items.BUDDING_AMETHYST, CoreBlocks.BUDDING_BEDROCK_ITEM),
			new TabEntry(vanillaTab("combat"), Items.TURTLE_HELMET, GravityLock.HEAVY_BOOTS),
			new TabEntry(vanillaTab("ingredients"), Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE, GravityLock.HEAVY_UPGRADE_TEMPLATE)
		);
	}

	public static void registerCommands(CommandDispatcher<CommandSourceStack> dispatcher) {
		if (StructureAudit.ENABLED) {
			dispatcher.register(
				Commands.literal("cubeaudit").requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
					.executes(command -> StructureAudit.print(command.getSource()))
					.then(Commands.literal("reset").executes(command -> {
						StructureAudit.reset();
						return 1;
					})));
		}
	}

	private CubismMod() {}
}

package dev.cubism;

import dev.cubism.core.CoreBlocks;
import dev.cubism.core.CoreCavern;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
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

	/**
	 * NeoForge accepts an entry only in the register event of its registry, so the loader calls this once for each of
	 * them. An item needs its block, and blocks come first.
	 */
	public static void register(ResourceKey<? extends Registry<?>> registry) {
		if (registry.equals(BuiltInRegistries.FEATURE.key())) {
			Registry.register(BuiltInRegistries.FEATURE, ResourceLocation.fromNamespaceAndPath(MOD_ID, "core_cavern"), CoreCavern.INSTANCE);
		} else if (registry.equals(BuiltInRegistries.BLOCK.key())) {
			CoreBlocks.registerBlocks();
		} else if (registry.equals(BuiltInRegistries.ITEM.key())) {
			CoreBlocks.registerItems();
		}
	}

	private CubismMod() {}
}

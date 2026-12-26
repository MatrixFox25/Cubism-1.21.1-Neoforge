package dev.cubism;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The constants of the mod. Registration of the blocks, items and packets returns with the phases that port them. */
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

	private CubismMod() {}
}

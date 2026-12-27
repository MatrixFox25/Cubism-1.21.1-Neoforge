package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(NoiseBasedChunkGenerator.class)
public abstract class ChunkGeneratorBiomesMixin {
	/**
	 * A chunk samples its biomes from its {@link SeamLayout#generationFloor}, and the cleared part under it takes the
	 * biomes of the lowest sampled row. Past the flat square of a face, every height of a column reads the climate at
	 * another surface point, and the climate under the floor was most of the biome work of the wide face regions.
	 */
	@ModifyExpressionValue(
		method = "doCreateBiomes",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/BelowZeroRetrogen;getBiomeResolver(Lnet/minecraft/world/level/biome/BiomeResolver;Lnet/minecraft/world/level/chunk/ChunkAccess;)Lnet/minecraft/world/level/biome/BiomeResolver;")
	)
	@SuppressWarnings("unchecked")
	private BiomeResolver cubism$biomesFromGenerationFloor(BiomeResolver resolver, @Local(argsOnly = true) ChunkAccess chunk) {
		SeamLayout layout = SeamLayout.of((ChunkGenerator) (Object) this);
		int floor = layout == null ? Integer.MIN_VALUE : layout.generationFloor(chunk.getPos());
		if (floor == Integer.MIN_VALUE || QuartPos.fromBlock(floor) <= QuartPos.fromBlock(chunk.getMinBuildHeight())) {
			return resolver;
		}
		int from = Math.min(QuartPos.fromBlock(floor), QuartPos.fromBlock(chunk.getMaxBuildHeight()) - 1);
		// Vanilla asks for every height. The lowest sampled row is kept, so that the part under it costs no climate.
		Holder<Biome>[] lowest = new Holder[16];
		return (x, y, z, sampler) -> {
			if (y > from) {
				return resolver.getNoiseBiome(x, y, z, sampler);
			}
			int cell = (x & 3) << 2 | z & 3;
			if (lowest[cell] == null) {
				lowest[cell] = resolver.getNoiseBiome(x, from, z, sampler);
			}
			return lowest[cell];
		};
	}
}

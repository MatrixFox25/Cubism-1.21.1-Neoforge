package dev.cubism.mixin.worldgen;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import com.mojang.serialization.JsonOps;
import dev.cubism.worldgen.CubeClimate;
import dev.cubism.worldgen.CubeDensityFunctions;
import dev.cubism.worldgen.CubeSettings;
import dev.cubism.worldgen.SeamRandomState;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link net.minecraft.server.level.ChunkMap} calls this right after it makes the RandomState of a level. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
	@Inject(method = "createState", at = @At("HEAD"))
	private void cubism$enableSeams(
		HolderLookup<StructureSet> structureSets, RandomState randomState, long seed, CallbackInfoReturnable<ChunkGeneratorStructureState> cir
	) {
		if (!((Object) this instanceof NoiseBasedChunkGenerator generator) || !SeamLayout.isSeam(generator)) {
			return;
		}
		SeamLayout layout;
		CubeSettings settings;
		if (SeamLayout.isNether(generator)) {
			// The server makes the overworld first. A cube Nether beside a world without a cube gets the smallest cube.
			SeamLayout overworld = SeamLayout.ofServerLevel(Level.OVERWORLD);
			layout = SeamLayout.nether(
				overworld != null ? overworld : new SeamLayout(CubeSettings.DEFAULT.diameterChunks()), generator.generatorSettings().value().noiseSettings().height()
			);
			// The options of the world shape the overworld only.
			settings = CubeSettings.DEFAULT;
		} else {
			settings = CubeSettings.of(generator);
			layout = SeamLayout.of(settings);
			CubismMod.LOGGER.info("Cube world settings: {}", CubeSettings.CODEC.encodeStart(JsonOps.INSTANCE, settings).getOrThrow());
		}
		CubeClimate.Source source = CubeClimate.source(generator.getBiomeSource());
		if (source != null) {
			CubeClimate.Finder.Factory finder = source.cubism$finder();
			source.cubism$setClimate(CubeClimate.of(
				settings, source.cubism$parameters(), finder == null ? null : finder.of(source.cubism$parameters(), layout), layout
			));
		}
		if (generator.getBiomeSource() instanceof CubeClimate.Wrapper wrapper) {
			wrapper.cubism$onCube(CubeDensityFunctions.visitor(layout, settings, seed));
		}
		((CubeSettings.Holder) (Object) generator).cubism$setLayout(layout);
		((SeamRandomState) (Object) randomState).cubism$enableSeams(layout, generator.generatorSettings().value(), settings, seed);
	}
}

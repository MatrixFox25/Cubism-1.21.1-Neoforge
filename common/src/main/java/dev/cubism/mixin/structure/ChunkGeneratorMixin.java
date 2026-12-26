package dev.cubism.mixin.structure;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.structure.FoldedStarts;
import dev.cubism.worldgen.structure.StructureMargins;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The margins and the folded starts of the structures of a cube. {@code mixin.worldgen} enables the seams first. */
@Mixin(ChunkGenerator.class)
public abstract class ChunkGeneratorMixin {
	@Inject(method = "createState", at = @At("RETURN"))
	private void cubism$registerMargins(
		HolderLookup<StructureSet> structureSets,
		RandomState randomState,
		long legacyLevelSeed,
		CallbackInfoReturnable<ChunkGeneratorStructureState> cir
	) {
		if ((Object) this instanceof NoiseBasedChunkGenerator generator && SeamLayout.isSeam(generator)) {
			StructureMargins.register(cir.getReturnValue(), SeamLayout.of(generator));
		}
	}

	/** After the starts of a chunk, the starts of other faces that fold over an edge into it. */
	@Inject(method = "createStructures", at = @At("TAIL"))
	private void cubism$foldStarts(
		RegistryAccess registries,
		ChunkGeneratorStructureState state,
		StructureManager structureManager,
		ChunkAccess centerChunk,
		StructureTemplateManager templates,
		CallbackInfo ci
	) {
		if ((Object) this instanceof NoiseBasedChunkGenerator generator && SeamLayout.isSeam(generator)) {
			FoldedStarts.addTo(generator, registries, state, structureManager, centerChunk, templates);
		}
	}
}

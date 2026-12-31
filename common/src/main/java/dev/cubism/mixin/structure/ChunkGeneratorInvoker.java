package dev.cubism.mixin.structure;

import com.mojang.datafixers.util.Pair;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ChunkGenerator.class)
public interface ChunkGeneratorInvoker {
	/** The structure that a placement chunk generates, as the search of /locate checks each chunk. */
	@Invoker("getStructureGeneratingAt")
	static @Nullable Pair<BlockPos, Holder<Structure>> cubism$structureGeneratingAt(
		Set<Holder<Structure>> structures, LevelReader level, StructureManager structureManager, boolean createReference,
		StructurePlacement placement, ChunkPos chunk
	) {
		throw new AssertionError();
	}

	/** Puts a start of the structure into the chunk. Mods turn vanilla structures off here. */
	@Invoker("tryGenerateStructure")
	boolean cubism$tryGenerate(
		StructureSet.StructureSelectionEntry entry, StructureManager manager, RegistryAccess registries, RandomState random, StructureTemplateManager templates,
		long seed, ChunkAccess chunk, ChunkPos chunkPos, SectionPos sectionPos
	);
}

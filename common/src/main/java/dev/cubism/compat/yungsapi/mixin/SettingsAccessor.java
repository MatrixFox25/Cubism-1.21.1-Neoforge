package dev.cubism.compat.yungsapi.mixin;

import com.yungnickyoung.minecraft.yungsapi.world.structure.jigsaw.assembler.JigsawStructureAssembler;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = JigsawStructureAssembler.Settings.class, remap = false)
public interface SettingsAccessor {
	@Accessor("chunkGenerator")
	ChunkGenerator cubism$chunkGenerator();
}

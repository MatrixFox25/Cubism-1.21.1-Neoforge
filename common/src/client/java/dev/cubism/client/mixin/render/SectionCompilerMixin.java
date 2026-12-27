package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.client.renderer.chunk.SectionCompiler;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The light of the terrain says which face it is on, so that each face shows its own time of day. */
@Mixin(SectionCompiler.class)
public abstract class SectionCompilerMixin {
	// NeoForge adds the overload with the additional renderers, and the one of vanilla calls it.
	@ModifyReturnValue(
		method = "compile(Lnet/minecraft/core/SectionPos;Lnet/minecraft/client/renderer/chunk/RenderChunkRegion;Lcom/mojang/blaze3d/vertex/VertexSorting;Lnet/minecraft/client/renderer/SectionBufferBuilderPack;Ljava/util/List;)Lnet/minecraft/client/renderer/chunk/SectionCompiler$Results;",
		at = @At("RETURN")
	)
	private SectionCompiler.Results cubism$tagLight(SectionCompiler.Results results, @Local(argsOnly = true) SectionPos section) {
		results.renderedLayers.values().forEach(mesh -> FaceLightmaps.tagTerrain(mesh, section.origin()));
		return results;
	}
}

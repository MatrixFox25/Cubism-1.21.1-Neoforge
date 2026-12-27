package dev.cubism.neoforge.clientmixin;

import net.minecraft.client.renderer.ViewArea;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ViewArea.class)
public interface ViewAreaInvoker {
	@Invoker("getRenderSectionAt")
	SectionRenderDispatcher.@Nullable RenderSection cubism$sectionAt(BlockPos pos);
}

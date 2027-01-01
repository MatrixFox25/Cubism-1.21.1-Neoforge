package dev.cubism.client.mixin.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cubism.client.debug.LoadTraceClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Counts the sections that are built, for the load trace. Those of the render thread hold up the frame. */
@Mixin(targets = "net.minecraft.client.renderer.chunk.SectionRenderDispatcher$RenderSection$RebuildTask")
public abstract class CompileTaskMixin {
	@Inject(method = "doTask", at = @At(value = "NEW", target = "net/minecraft/client/renderer/chunk/SectionRenderDispatcher$CompiledSection"))
	private void cubism$countCompiled(CallbackInfoReturnable<?> cir) {
		LoadTraceClient.COMPILED.incrementAndGet();
		if (RenderSystem.isOnRenderThread()) {
			LoadTraceClient.count("compile.renderThread");
		}
	}
}

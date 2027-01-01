package dev.cubism.client.mixin.gui;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.debug.LoadTraceClient;
import dev.cubism.client.gui.CubeLoadingView;
import dev.cubism.debug.LoadTrace;
import dev.cubism.worldgen.CubePregen;
import dev.cubism.worldgen.CubeSettings;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * While a new cube world of this game pre-generates, the loading screen draws the cube in place of the square map
 * around the spawn. The progress comes from the integrated server.
 */
@Mixin(LevelLoadingScreen.class)
public abstract class LevelLoadingScreenMixin {
	@Unique
	private static final float PREGEN_SHARE = 0.9F;

	/** The height of the drawn cube over the middle of the screen, or 0 for the vanilla map. */
	@Unique
	private int cubism$halfHeight;

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;renderChunks(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/server/level/progress/StoringChunkProgressListener;IIII)V"))
	private void cubism$drawCube(GuiGraphics graphics, StoringChunkProgressListener listener, int x, int y, int size, int margin, Operation<Void> original) {
		CubePregen.Progress progress = cubism$pregen();
		if (progress == null) {
			this.cubism$halfHeight = 0;
			original.call(graphics, listener, x, y, size, margin);
			return;
		}
		progress.poll();
		graphics.drawManaged(() -> this.cubism$halfHeight = CubeLoadingView.draw(graphics, progress, x, y, graphics.guiHeight() / 2 - 45));
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;drawCenteredString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V"))
	private void cubism$raiseText(GuiGraphics graphics, Font font, Component text, int x, int y, int color, Operation<Void> original) {
		original.call(graphics, font, text, x, this.cubism$halfHeight == 0 ? y : graphics.guiHeight() / 2 - this.cubism$halfHeight - 20, color);
	}

	/** Vanilla counts only the chunks of the spawn area. Pre-generation comes before them, so it has its own share. */
	@WrapOperation(method = "getFormattedProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/progress/StoringChunkProgressListener;getProgress()I"))
	private int cubism$addPregenProgress(StoringChunkProgressListener listener, Operation<Integer> original) {
		int vanilla = Mth.clamp(original.call(listener), 0, 100);
		CubePregen.Progress progress = cubism$pregen();
		if (progress == null) {
			return vanilla;
		}
		int total = progress.pregenTotal;
		int done = progress.pregenDone;
		float pregen = progress.settings.pregen() == CubeSettings.Pregen.SPAWN_FACE ? CubeLoadingView.fullShare(progress) : (float) done / total;
		return Math.round(done < total ? 100.0F * PREGEN_SHARE * pregen : 100.0F * PREGEN_SHARE + (1.0F - PREGEN_SHARE) * vanilla);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$traceOpen(CallbackInfo ci) {
		LoadTrace.event("client: loading screen opened");
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void cubism$traceClose(CallbackInfo ci) {
		LoadTraceClient.loadingScreenClosed();
	}

	/** The pre-generation of a new cube world in this game, or null: those worlds keep the vanilla map. */
	@Unique
	private static CubePregen.@Nullable Progress cubism$pregen() {
		CubePregen.Progress progress = CubePregen.progress();
		return progress != null && progress.pregenTotal > 0 ? progress : null;
	}
}

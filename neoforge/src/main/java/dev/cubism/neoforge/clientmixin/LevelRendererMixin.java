package dev.cubism.neoforge.clientmixin;

import dev.cubism.neoforge.client.TurnedFaces;
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Block and light changes mark sections of the view area only. The turned faces hear of them here. */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
	@Inject(method = "setSectionDirty(IIIZ)V", at = @At("HEAD"))
	private void cubism$dirtyTurned(int x, int y, int z, boolean onMainThread, CallbackInfo ci) {
		TurnedFaces.setDirty(x, y, z);
	}
}

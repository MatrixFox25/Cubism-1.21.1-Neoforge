package dev.cubism.mixin.worldgen;

import dev.cubism.cube.SeamLayout;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	/** The Nether takes its size from the layout of the overworld, which is made first. */
	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$register(CallbackInfo ci) {
		SeamLayout.registerServerLevel((ServerLevel) (Object) this);
	}
}

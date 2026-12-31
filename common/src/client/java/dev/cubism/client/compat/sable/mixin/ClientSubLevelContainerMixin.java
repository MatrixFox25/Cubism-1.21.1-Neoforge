package dev.cubism.client.compat.sable.mixin;

import dev.cubism.client.compat.sable.ShipView;
import dev.ryanhcode.sable.api.sublevel.ClientSubLevelContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ClientSubLevelContainer.class, remap = false)
public abstract class ClientSubLevelContainerMixin {
	@Inject(method = "tick", at = @At("TAIL"))
	private void cubism$carryPlayer(CallbackInfo ci) {
		ShipView.carryPlayer((ClientSubLevelContainer) (Object) this);
	}
}

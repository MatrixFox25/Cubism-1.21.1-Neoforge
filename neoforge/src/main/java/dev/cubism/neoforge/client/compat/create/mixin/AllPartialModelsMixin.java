package dev.cubism.neoforge.client.compat.create.mixin;

import com.simibubi.create.AllPartialModels;
import dev.cubism.neoforge.client.compat.create.EdgeBeltModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AllPartialModels.class)
public abstract class AllPartialModelsMixin {
	@Inject(method = "init", at = @At("TAIL"))
	private static void cubism$beltModels(CallbackInfo ci) {
		EdgeBeltModel.init();
	}
}

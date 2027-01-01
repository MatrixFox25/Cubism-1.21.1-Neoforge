package dev.cubism.compat.lostcities.mixin;

import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.gen.Scattered;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The plan of a building outside the cities asks this for each of its chunks, so none is cut in half. */
@Mixin(value = Scattered.class, remap = false)
public abstract class ScatteredMixin {
	@Inject(method = "avoidScattered", at = @At("HEAD"), cancellable = true)
	private static void cubism$notAtEdge(LostCityTerrainFeature feature, BuildingInfo info, CallbackInfoReturnable<Boolean> cir) {
		if (CityLimits.closed(info.coord)) {
			cir.setReturnValue(true);
		}
	}
}

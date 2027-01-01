package dev.cubism.compat.lostcities.mixin;

import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import mcjty.lostcities.worldgen.gen.Railways;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A dungeon stands beside the last chunk of a line, where the diagonal would cut it. */
@Mixin(value = Railways.class, remap = false)
public abstract class RailwaysMixin {
	@Inject(method = "generateRailwayDungeons", at = @At("HEAD"), cancellable = true)
	private static void cubism$notAtEdge(LostCityTerrainFeature feature, BuildingInfo info, CallbackInfo ci) {
		if (CityLimits.closed(info.coord)) {
			ci.cancel();
		}
	}
}

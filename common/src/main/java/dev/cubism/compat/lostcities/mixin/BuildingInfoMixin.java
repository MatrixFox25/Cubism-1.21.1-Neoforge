package dev.cubism.compat.lostcities.mixin;

import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Every plan of a city asks here: streets, buildings of several chunks, stations and the ends of a highway. */
@Mixin(value = BuildingInfo.class, remap = false)
public abstract class BuildingInfoMixin {
	@Inject(method = "isCityRaw", at = @At("HEAD"), cancellable = true)
	private static void cubism$endBeforeEdge(ChunkCoord coord, IDimensionInfo provider, LostCityProfile profile, CallbackInfoReturnable<Boolean> cir) {
		if (CityLimits.closed(coord)) {
			cir.setReturnValue(false);
		}
	}

	/** A bridge looks for a city on the far side, which in storage can be on another face. */
	@Inject(method = "isSuitableForBridge", at = @At("HEAD"), cancellable = true)
	private void cubism$noBridgeOffTheFace(IDimensionInfo provider, BuildingInfo info, CallbackInfoReturnable<Boolean> cir) {
		if (CityLimits.closed(info.coord)) {
			cir.setReturnValue(false);
		}
	}
}

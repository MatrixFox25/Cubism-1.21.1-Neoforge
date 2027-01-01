package dev.cubism.compat.lostcities.mixin;

import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.lost.Railway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The grid of the railways has no end, and the lines of two faces do not meet. A line ends in the ground before an edge. */
@Mixin(value = Railway.class, remap = false)
public abstract class RailwayMixin {
	@Inject(method = "getRailChunkType", at = @At("HEAD"), cancellable = true)
	private static void cubism$endBeforeEdge(
		ChunkCoord coord, IDimensionInfo provider, LostCityProfile profile, CallbackInfoReturnable<Railway.RailChunkInfo> cir
	) {
		if (CityLimits.closed(coord)) {
			cir.setReturnValue(Railway.RailChunkInfo.NOTHING);
		}
	}
}

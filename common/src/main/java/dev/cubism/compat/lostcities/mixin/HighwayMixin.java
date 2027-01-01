package dev.cubism.compat.lostcities.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.lost.Highway;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The older kind of highway runs along the noise until it ends, and then needs a city at its ends. */
@Mixin(value = Highway.class, remap = false)
public abstract class HighwayMixin {
	@ModifyReturnValue(method = {"hasXHighway", "hasZHighway"}, at = @At("RETURN"))
	private static boolean cubism$endBeforeEdge(boolean original, @Local(argsOnly = true) ChunkCoord coord) {
		return original && !CityLimits.closed(coord);
	}
}

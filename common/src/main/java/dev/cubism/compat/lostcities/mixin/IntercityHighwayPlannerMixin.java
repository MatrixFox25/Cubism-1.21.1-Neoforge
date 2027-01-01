package dev.cubism.compat.lostcities.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.worldgen.highway.CityPotential;
import mcjty.lostcities.worldgen.highway.HighwayHub;
import mcjty.lostcities.worldgen.highway.HighwayHubPersistence;
import mcjty.lostcities.worldgen.highway.HighwayLevelSource;
import mcjty.lostcities.worldgen.highway.HighwayPlannerSettings;
import mcjty.lostcities.worldgen.highway.IntercityHighwayPlanner;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A highway between two cities runs straight through the storage. It joins only cities of one face. */
@Mixin(value = IntercityHighwayPlanner.class, remap = false)
public abstract class IntercityHighwayPlannerMixin {
	@Unique
	private ResourceKey<Level> cubism$dimension;

	@Inject(
		method = "<init>(JLjava/lang/String;Lmcjty/lostcities/worldgen/highway/HighwayPlannerSettings;Lmcjty/lostcities/worldgen/highway/CityPotential;Lmcjty/lostcities/worldgen/highway/HighwayLevelSource;Lmcjty/lostcities/worldgen/highway/HighwayHubPersistence;)V",
		at = @At("RETURN")
	)
	private void cubism$keepDimension(
		long seed, String dimension, HighwayPlannerSettings settings, CityPotential potential, HighwayLevelSource levels,
		HighwayHubPersistence hubs, CallbackInfo ci
	) {
		this.cubism$dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(dimension));
	}

	/** A negative score is no candidate. */
	@WrapOperation(method = "calculateHub", at = @At(value = "INVOKE", target = "Lmcjty/lostcities/worldgen/highway/CityPotential;getScoreWithUpperBound(III)I"))
	private int cubism$hubOnFace(CityPotential potential, int chunkX, int chunkZ, int required, Operation<Integer> original) {
		return CityLimits.closed(this.cubism$dimension, chunkX, chunkZ) ? -1 : original.call(potential, chunkX, chunkZ, required);
	}

	@ModifyReturnValue(method = "hasRailwayClearRoute", at = @At("RETURN"))
	private boolean cubism$stayOnFace(boolean original, @Local(argsOnly = true, ordinal = 0) HighwayHub first, @Local(argsOnly = true, ordinal = 1) HighwayHub second) {
		return original && CityLimits.sameFace(this.cubism$dimension, first.chunkX(), first.chunkZ(), second.chunkX(), second.chunkZ());
	}
}

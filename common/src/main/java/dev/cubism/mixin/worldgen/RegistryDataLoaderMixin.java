package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.CubeTerrain;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryDataLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Here the settings are read, for a server and for the screens that make a world, and no mod has changed them yet. */
@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {
	@ModifyReturnValue(
		method = "load(Lnet/minecraft/resources/RegistryDataLoader$LoadingFunction;Lnet/minecraft/core/RegistryAccess;Ljava/util/List;)Lnet/minecraft/core/RegistryAccess$Frozen;",
		at = @At("RETURN")
	)
	private static RegistryAccess.Frozen cubism$followVanilla(RegistryAccess.Frozen registries) {
		registries.registry(Registries.NOISE_SETTINGS).ifPresent(CubeTerrain::followVanilla);
		return registries;
	}
}

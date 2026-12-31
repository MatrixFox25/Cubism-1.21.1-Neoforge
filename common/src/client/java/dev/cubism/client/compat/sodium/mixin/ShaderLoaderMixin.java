package dev.cubism.client.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.compat.sodium.TerrainShaderPatch;
import net.caffeinemc.mods.sodium.client.gl.shader.ShaderLoader;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ShaderLoader.class, remap = false)
public abstract class ShaderLoaderMixin {
	@ModifyReturnValue(method = "getShaderSource", at = @At("RETURN"))
	private static String cubism$patchTerrain(String source, @Local(argsOnly = true) ResourceLocation location) {
		return TerrainShaderPatch.patch(location, source);
	}
}

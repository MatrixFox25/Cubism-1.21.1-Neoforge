package dev.cubism.neoforge.testmixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.CubismMod;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.resources.ResourceKey;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game test server makes a flat world. The seam tests need a cube, so a system property swaps the preset. */
@Mixin(GameTestServer.class)
public abstract class GameTestServerMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/core/Registry;getHolderOrThrow(Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/core/Holder$Reference;"))
	private static Holder.Reference<?> cubism$cubeWorld(Registry<?> registry, ResourceKey<?> key, Operation<Holder.Reference<?>> original) {
		boolean swap = Boolean.getBoolean("cubism.gametest.cube") && key == net.minecraft.world.level.levelgen.presets.WorldPresets.FLAT;
		return original.call(registry, swap ? CubismMod.CUBE_PRESET : key);
	}
}

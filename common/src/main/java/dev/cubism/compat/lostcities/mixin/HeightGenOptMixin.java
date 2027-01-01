package dev.cubism.compat.lostcities.mixin;

import mcjty.lostcities.worldgen.HeightGenOpt;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import dev.cubism.cube.SeamLayout;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The option for faster heights reads the noise with a copy of the vanilla code, which does not know of the edges. */
@Mixin(value = HeightGenOpt.class, remap = false)
public abstract class HeightGenOptMixin {
	@Inject(method = "getBaseHeight", at = @At("HEAD"), cancellable = true)
	private static void cubism$heightOnCube(
		NoiseBasedChunkGenerator generator, int x, int z, WorldGenLevel level, RandomState random, CallbackInfoReturnable<Integer> cir
	) {
		if (SeamLayout.of(level.getLevel()) != null) {
			cir.setReturnValue(generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random));
		}
	}
}

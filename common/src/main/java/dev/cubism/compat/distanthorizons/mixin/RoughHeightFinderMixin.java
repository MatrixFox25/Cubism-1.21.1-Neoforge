package dev.cubism.compat.distanthorizons.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceDensitySampler_neoforge;
import com.seibel.distanthorizons.common.wrappers.worldGeneration.roughSurface.height.DhRoughSurfaceHeightFinder_neoforge;
import dev.cubism.cube.SeamLayout;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Finds the ground of the cube for the quick pass of Distant Horizons, see {@link RoughSurfaceGeneratorMixin}. */
@Mixin(value = DhRoughSurfaceHeightFinder_neoforge.class, remap = false)
abstract class RoughHeightFinderMixin {
	@Unique
	private @Nullable SeamLayout cubism$layout;

	/**
	 * DH makes a random state of its own for a density without caves. It knows no cube, and gives the vanilla terrain at
	 * the storage position. The density of the level is on the cube.
	 */
	@Inject(method = "tryCreateCavelessSampler", at = @At("HEAD"), cancellable = true)
	private void cubism$terrainOnCube(ServerLevel level, RandomState random, DensityFunction density, DhRoughSurfaceDensitySampler_neoforge sampler,
			CallbackInfoReturnable<DhRoughSurfaceDensitySampler_neoforge> cir) {
		this.cubism$layout = SeamLayout.of(level);
		if (this.cubism$layout != null) {
			cir.setReturnValue(null);
		}
	}

	/**
	 * Near an edge the terrain noise holds the next face as a wall up to the top of the cube, and the chunk pass clears
	 * it. The quick pass found the top of that wall as the surface and drew tall stone slabs along the edges. The
	 * search now counts only blocks inside the wedge of the column, as the chunk pass keeps them.
	 */
	@WrapOperation(method = "findYAboveSurface(Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/roughSurface/height/DhRoughSurfaceDensitySampler_neoforge;ZII)I",
		at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/common/wrappers/worldGeneration/roughSurface/height/DhRoughSurfaceDensitySampler_neoforge;sampleValue(III)F"))
	private float cubism$solidInWedge(DhRoughSurfaceDensitySampler_neoforge sampler, int x, int y, int z, Operation<Float> original) {
		SeamLayout layout = this.cubism$layout;
		return layout != null && !layout.insideWedge(x, y, z) ? -1.0F : original.call(sampler, x, y, z);
	}
}

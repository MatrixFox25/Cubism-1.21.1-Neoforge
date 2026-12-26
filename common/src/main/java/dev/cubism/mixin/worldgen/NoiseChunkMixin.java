package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.worldgen.SeamFluidPicker;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.NoiseChunk;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Terrain, height searches and carvers all ask the aquifer of the noise chunk. */
@Mixin(NoiseChunk.class)
public abstract class NoiseChunkMixin {
	@Shadow @Final @Mutable private Aquifer aquifer;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$seaOfTheCube(CallbackInfo ci, @Local(argsOnly = true) Aquifer.FluidPicker picker) {
		if (picker instanceof SeamFluidPicker sea) {
			this.aquifer = sea.around(this.aquifer);
		}
	}
}

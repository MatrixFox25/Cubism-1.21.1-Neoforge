package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class MinecraftServerMixin {
	/**
	 * Vanilla searches up to 2048 blocks from the origin for land, which leads into other face regions and the space
	 * between wedges. Here the search stays near the center of the spawn face, away from the mountain rims of the
	 * edges. The fitness is the vanilla one.
	 */
	@WrapOperation(
		method = "setInitialSpawn",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/biome/Climate$Sampler;findSpawnPosition()Lnet/minecraft/core/BlockPos;")
	)
	private static BlockPos cubism$spawnOnFace(Climate.Sampler sampler, Operation<BlockPos> original, @Local(argsOnly = true) ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		return layout == null ? original.call(sampler) : cubism$searchFace(sampler, layout, level);
	}

	@Unique
	private static BlockPos cubism$searchFace(Climate.Sampler sampler, SeamLayout layout, ServerLevel level) {
		// Past Huge, the search stays near the face center: a Planetary face has a billion candidate columns.
		int limit = Math.min(layout.radius / 2, 1024);
		int offset = layout.offsetX(CubeSettings.of(level.getChunkSource().getGenerator()).spawnFaceIndex());
		BlockPos best = new BlockPos(offset, 0, 0);
		long bestFitness = Long.MAX_VALUE;
		for (int x = -limit; x <= limit; x += 16) {
			for (int z = -limit; z <= limit; z += 16) {
				Climate.TargetPoint at = sampler.sample(QuartPos.fromBlock(offset + x), 0, QuartPos.fromBlock(z));
				Climate.TargetPoint surface = new Climate.TargetPoint(
					at.temperature(), at.humidity(), at.continentalness(), at.erosion(), 0L, at.weirdness()
				);
				long fitness = Long.MAX_VALUE;
				for (Climate.ParameterPoint target : sampler.spawnTarget()) {
					fitness = Math.min(fitness, target.fitness(surface));
				}
				fitness = fitness * 2048L * 2048L + (long) x * x + (long) z * z;
				if (fitness < bestFitness) {
					bestFitness = fitness;
					best = new BlockPos(offset + x, 0, z);
				}
			}
		}
		return best;
	}

	@Inject(method = "stopServer", at = @At("TAIL"))
	private void cubism$forgetLevels(CallbackInfo ci) {
		SeamLayout.clearServerLevels();
	}
}

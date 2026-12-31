package dev.cubism.mixin.worldgen;

import dev.cubism.worldgen.CubeTerrain;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.Map;

/** The dimensions of a data pack come before those of the world. */
@Mixin(WorldDimensions.class)
public abstract class WorldDimensionsMixin {
	@Shadow
	@Final
	private Map<ResourceKey<LevelStem>, LevelStem> dimensions;

	@ModifyVariable(method = "bake", at = @At("HEAD"), argsOnly = true)
	private Registry<LevelStem> cubism$keepCubes(Registry<LevelStem> packs) {
		return CubeTerrain.keepCubes(packs, this.dimensions);
	}
}

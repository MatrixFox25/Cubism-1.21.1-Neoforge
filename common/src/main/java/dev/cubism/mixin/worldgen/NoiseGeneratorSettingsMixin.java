package dev.cubism.mixin.worldgen;

import dev.cubism.worldgen.CubeTerrain;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

@Mixin(NoiseGeneratorSettings.class)
public abstract class NoiseGeneratorSettingsMixin implements CubeTerrain.Follower {
	@Shadow @Final @Mutable private NoiseSettings noiseSettings;
	@Shadow @Final @Mutable private BlockState defaultBlock;
	@Shadow @Final @Mutable private BlockState defaultFluid;
	@Shadow @Final @Mutable private NoiseRouter noiseRouter;
	@Shadow @Final @Mutable private SurfaceRules.RuleSource surfaceRule;
	@Shadow @Final @Mutable private List<Climate.ParameterPoint> spawnTarget;
	@Shadow @Final @Mutable private int seaLevel;
	@Shadow @Final @Mutable private boolean disableMobGeneration;
	@Shadow @Final @Mutable private boolean aquifersEnabled;
	@Shadow @Final @Mutable private boolean oreVeinsEnabled;
	@Shadow @Final @Mutable private boolean useLegacyRandomSource;

	@Override
	public void cubism$follow(NoiseGeneratorSettings source, NoiseSettings noise) {
		this.noiseSettings = noise;
		this.defaultBlock = source.defaultBlock();
		this.defaultFluid = source.defaultFluid();
		this.noiseRouter = source.noiseRouter();
		this.surfaceRule = source.surfaceRule();
		this.spawnTarget = source.spawnTarget();
		this.seaLevel = source.seaLevel();
		this.disableMobGeneration = source.disableMobGeneration();
		this.aquifersEnabled = source.aquifersEnabled();
		this.oreVeinsEnabled = source.oreVeinsEnabled();
		this.useLegacyRandomSource = source.useLegacyRandomSource();
	}
}

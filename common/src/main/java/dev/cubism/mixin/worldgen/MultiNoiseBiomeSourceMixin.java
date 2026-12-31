package dev.cubism.mixin.worldgen;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.worldgen.CubeClimate;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Every biome of a level comes through the two resolvers of its biome source: the one for a whole chunk and the one
 * for single positions, which structures and {@code /locate} use. Both go through the face rules of the cube.
 */
@Mixin(MultiNoiseBiomeSource.class)
public abstract class MultiNoiseBiomeSourceMixin implements CubeClimate.Source {
	@Unique
	private volatile @Nullable CubeClimate cubism$climate;

	@Unique
	private CubeClimate.Finder.@Nullable Factory cubism$finder;

	@Shadow
	protected abstract Climate.ParameterList<Holder<Biome>> parameters();

	@Override
	public @Nullable CubeClimate cubism$climate() {
		return this.cubism$climate;
	}

	@Override
	public void cubism$setClimate(@Nullable CubeClimate climate) {
		this.cubism$climate = climate;
	}

	@Override
	public Climate.ParameterList<Holder<Biome>> cubism$parameters() {
		return this.parameters();
	}

	@Override
	public CubeClimate.Finder.@Nullable Factory cubism$finder() {
		return this.cubism$finder;
	}

	@Override
	public void cubism$setFinder(CubeClimate.Finder.Factory finder) {
		this.cubism$finder = finder;
	}

	@WrapMethod(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;")
	private Holder<Biome> cubism$faceBiome(int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> original) {
		CubeClimate climate = this.cubism$climate;
		return climate == null ? original.call(x, y, z, sampler) : climate.atStorage(x, y, z, sampler.sample(x, y, z));
	}
}

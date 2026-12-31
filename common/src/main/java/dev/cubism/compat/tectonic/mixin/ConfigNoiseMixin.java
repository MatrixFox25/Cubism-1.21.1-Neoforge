package dev.cubism.compat.tectonic.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.tectonic.worldgen.densityfunction.ConfigNoise;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The 2D noise of Tectonic turns into vanilla nodes when it is mapped, but not when "smoother scaling" is on in its
 * config. Then it stays, and each face read it at its own storage position.
 */
@Mixin(value = ConfigNoise.class, remap = false)
public abstract class ConfigNoiseMixin implements PlacedFunction, PlacedFunction.Noise {
	@ModifyReturnValue(method = "mapAll", at = @At("RETURN"))
	private DensityFunction cubism$visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return PlacedFunction.visit(mapped, visitor);
	}

	@Override
	public DensityFunction cubism$onCube(Placer placer) {
		ConfigNoise self = (ConfigNoise) (Object) this;
		double reach = self.noise().maxValue() * Math.abs(self.multiplier());
		return placer.surfaceNoise(
			this, self.scale(), self.smootherScaling() ? self.scale() : 1.0, self.shiftX(), null, self.shiftZ(), self.offset() - reach, self.offset() + reach
		);
	}

	@Override
	public double cubism$sample(double x, double y, double z) {
		ConfigNoise self = (ConfigNoise) (Object) this;
		return self.noise().getValue(x, y, z) * self.multiplier() + self.offset();
	}
}

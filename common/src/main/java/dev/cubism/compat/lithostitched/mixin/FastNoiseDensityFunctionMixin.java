package dev.cubism.compat.lithostitched.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.lithostitched.impl.worldgen.densityfunction.FastNoiseDensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = FastNoiseDensityFunction.class, remap = false)
public abstract class FastNoiseDensityFunctionMixin implements PlacedFunction, PlacedFunction.Noise {
	@ModifyReturnValue(method = "mapAll", at = @At("RETURN"))
	private DensityFunction cubism$visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return PlacedFunction.visit(mapped, visitor);
	}

	@Override
	public DensityFunction cubism$onCube(Placer placer) {
		FastNoiseDensityFunction self = (FastNoiseDensityFunction) (Object) this;
		return self.yScale() == 0.0
			? placer.surfaceNoise(this, self.xzScale(), 1.0, self.shiftX(), self.shiftY(), self.shiftZ(), self.minValue(), self.maxValue())
			: placer.inFaces(self);
	}

	@Override
	public double cubism$sample(double x, double y, double z) {
		return ((FastNoiseDensityFunction) (Object) this).config().value().sample(x, y, z);
	}
}

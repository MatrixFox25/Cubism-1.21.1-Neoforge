package dev.cubism.compat.lithostitched.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.lithostitched.impl.worldgen.densityfunction.AxisDensityFunction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AxisDensityFunction.class, remap = false)
public abstract class AxisDensityFunctionMixin implements PlacedFunction {
	@ModifyReturnValue(method = "mapAll", at = @At("RETURN"))
	private DensityFunction cubism$visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return PlacedFunction.visit(mapped, visitor);
	}

	@Override
	public DensityFunction cubism$onCube(Placer placer) {
		AxisDensityFunction self = (AxisDensityFunction) (Object) this;
		return self.axis() == Direction.Axis.Y ? placer.height() : placer.atCube(self);
	}
}

package dev.cubism.compat.lithostitched.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.lithostitched.impl.worldgen.densityfunction.ShiftDensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The shift moves the position in the cube, not in the storage, where it would leave the face at an edge. */
@Mixin(value = ShiftDensityFunction.class, remap = false)
public abstract class ShiftDensityFunctionMixin implements PlacedFunction {
	@ModifyReturnValue(method = "mapAll", at = @At("RETURN"))
	private DensityFunction cubism$visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return PlacedFunction.visit(mapped, visitor);
	}

	@Override
	public DensityFunction cubism$onCube(Placer placer) {
		ShiftDensityFunction self = (ShiftDensityFunction) (Object) this;
		ShiftDensityFunction shift = new ShiftDensityFunction(
			placer.fromCube(self.input()), placer.fromCube(self.shiftX()), placer.fromCube(self.shiftY()), placer.fromCube(self.shiftZ())
		);
		boolean flat = placer.isAlongSurface(self.input()) && placer.isAlongSurface(self.shiftX()) && placer.isAlongSurface(self.shiftY())
			&& placer.isAlongSurface(self.shiftZ());
		return flat ? placer.atSurface(shift) : placer.atCube(shift);
	}
}

package dev.cubism.compat.lithostitched.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.lithostitched.impl.worldgen.densityfunction.CellularDensityFunction;
import net.minecraft.world.level.levelgen.DensityFunction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Flat cells become the cells of a 3D grid that the cube surface cuts, so that a cell goes on over an edge. */
@Mixin(value = CellularDensityFunction.class, remap = false)
public abstract class CellularDensityFunctionMixin implements PlacedFunction {
	@ModifyReturnValue(method = "mapAll", at = @At("RETURN"))
	private DensityFunction cubism$visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return PlacedFunction.visit(mapped, visitor);
	}

	@Override
	public DensityFunction cubism$onCube(Placer placer) {
		CellularDensityFunction self = (CellularDensityFunction) (Object) this;
		CellularDensityFunction.GridDimensions grid = self.gridDimensions();
		if (!grid.is2d() && grid.horizontal() != grid.vertical()) {
			return placer.inFaces(self);
		}
		// The condition is computed at the middle of a cell, which is a cube position here.
		CellularDensityFunction cells = new CellularDensityFunction(
			self.condition().map(condition -> new CellularDensityFunction.CellCondition(
				placer.fromCube(condition.function()), condition.range(), condition.fallbackValue()
			)),
			new CellularDensityFunction.GridDimensions(grid.horizontal(), grid.horizontal()), self.jitter(), self.returnType(), self.salt()
		);
		return grid.is2d() ? placer.atSurface(cells) : placer.atCube(cells);
	}
}

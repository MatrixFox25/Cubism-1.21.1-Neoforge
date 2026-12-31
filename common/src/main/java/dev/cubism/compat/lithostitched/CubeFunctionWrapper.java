package dev.cubism.compat.lithostitched;

import dev.cubism.worldgen.PlacedFunction;
import dev.worldgen.lithostitched.api.worldgen.util.DensityFunctionWrapper;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Lithostitched maps the functions of its biome injectors with a class of its own. This one puts them on the cube. */
public final class CubeFunctionWrapper extends DensityFunctionWrapper implements PlacedFunction.CubeVisitor {
	private final DensityFunction.Visitor cube;

	public CubeFunctionWrapper(DensityFunction.Visitor cube) {
		// The noises have their seeds already, so nothing of the parent class runs.
		super(0L, false, null, null);
		this.cube = cube;
	}

	@Override
	public DensityFunction apply(DensityFunction function) {
		return this.cube.apply(function);
	}

	@Override
	public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
		return this.cube.visitNoise(noise);
	}
}

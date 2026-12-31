package dev.cubism.worldgen;

import net.minecraft.world.level.levelgen.DensityFunction;
import org.jetbrains.annotations.Nullable;

/**
 * A density function of another mod that reads its position. A compat mixin implements this on it. The rewrite of
 * {@link CubeDensityFunctions} knows the functions of vanilla only, and one that it leaves alone reads the storage
 * position, so that the faces do not meet.
 */
public interface PlacedFunction {
	/** The function on the cube. Its inputs are on the cube already. */
	DensityFunction cubism$onCube(Placer placer);

	/** A noise that is read at any point. The function of the mod implements it, so that equal functions give equal nodes. */
	interface Noise {
		double cubism$sample(double x, double y, double z);
	}

	/**
	 * Mods write {@code mapAll} without showing the function itself to the visitor, which vanilla does. A mixin passes the
	 * result of {@code mapAll} here, so that the rewrite sees it.
	 */
	static DensityFunction visit(DensityFunction mapped, DensityFunction.Visitor visitor) {
		return visitor instanceof CubeVisitor && mapped instanceof PlacedFunction ? visitor.apply(mapped) : mapped;
	}

	/** A visitor that puts functions on the cube. */
	interface CubeVisitor extends DensityFunction.Visitor {}

	/** The ways to put a function on the cube. */
	interface Placer {
		/**
		 * A 2D noise, read at the point of the cube surface: the point times {@code scale}, plus each shift times
		 * {@code shiftScale}. {@code shiftY} can be null.
		 */
		DensityFunction surfaceNoise(
			Noise noise, double scale, double shiftScale, DensityFunction shiftX, @Nullable DensityFunction shiftY, DensityFunction shiftZ, double min, double max
		);

		/** Whether a function on the cube takes nothing of the position but the point of the cube surface under it. */
		boolean isAlongSurface(DensityFunction function);

		/** A function with a flat pattern of its own, computed at the point of the cube surface as a cube position. */
		DensityFunction atSurface(DensityFunction function);

		/** A 3D function without a preferred axis, computed at the cube position. */
		DensityFunction atCube(DensityFunction function);

		/** A 3D function with a vertical axis: computed in the frame of each face, and mixed across the diagonals. */
		DensityFunction inFaces(DensityFunction function);

		/** A function on the cube for code that has a cube position, such as the input of a shift or of a cell. */
		DensityFunction fromCube(DensityFunction function);

		/** The height over the rounded cube, as a vanilla Y. */
		DensityFunction height();
	}
}

package dev.cubism.worldgen;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import dev.cubism.core.CoreCavern;
import net.minecraft.core.Direction;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * Makes a 1.21.1 noise router work on the cube. It stays in storage coordinates, so interpolation cells and height
 * searches work in the upright face frame, as in a vanilla world. Only the nodes that read their position are replaced,
 * each by one that turns the storage position into the cube position itself:
 * <ul>
 * <li>2D noise, such as the climate, is read at the point of the cube surface under the position.</li>
 * <li>Vertical gradients measure height from the rounded cube.</li>
 * <li>3D noise with a vertical axis of its own, such as caves and the terrain noise, is read in the frame of each face
 * and blended across the diagonals.</li>
 * <li>Other 3D noise is read at the cube position.</li>
 * </ul>
 * The 2D caches of vanilla go by x and z, and a value on the cube depends on all three coordinates. In their place,
 * {@link SurfaceCache} goes by the point of the cube surface.
 * <p>
 * The functions of other mods go through {@link PlacedFunction}.
 * <p>
 * Not ported from upstream: the edge land bias, which is off there.
 */
public final class CubeDensityFunctions {
	/** A noise that is stretched along Y is read in the face frame, and mixed with the next face this close to a diagonal. */
	private static final int BLEND = 16;
	/**
	 * The highest vanilla Y of the floor gradient of the Nether. The rounded cube lies outside the square one, so on a
	 * rounded floor the ground near an edge sinks under storage Y 0, and lava floods the bedrock there. A square floor
	 * keeps the ground at the bedrock, and the roof still bends over each edge.
	 */
	private static final int SQUARE_FLOOR_TOP = 64;

	private CubeDensityFunctions() {}

	public static NoiseRouter onCube(NoiseRouter router, SeamLayout layout, CubeSettings settings, long seed) {
		NoiseRouter cube = router.mapAll(new Rewrite(layout, settings, seed));
		// A flat cube is solid up to its surface. The terrain step then sets every block by its depth.
		return layout.flat() == null ? cube : new NoiseRouter(
			cube.barrierNoise(), cube.fluidLevelFloodednessNoise(), cube.fluidLevelSpreadNoise(), cube.lavaNoise(), cube.temperature(),
			cube.vegetation(), cube.continents(), cube.erosion(), cube.depth(), cube.ridges(), cube.initialDensityWithoutJaggedness(),
			new FlatGround(layout), cube.veinToggle(), cube.veinRidged(), cube.veinGap()
		);
	}

	/** What puts the functions that a mod reads outside the router, such as those that pick its biomes, on the cube. */
	public static DensityFunction.Visitor visitor(SeamLayout layout, CubeSettings settings, long seed) {
		return new Rewrite(layout, settings, seed);
	}

	/** {@code mapAll} visits the children of a node first, so each case here gets rewritten children. */
	private static final class Rewrite implements PlacedFunction.CubeVisitor, PlacedFunction.Placer {
		private final SeamLayout layout;
		/** See {@code SeamDensity} upstream: the climate of the small Nether is read halfway up its cave. */
		private final int surfaceNoiseRadius;
		private final Map<DensityFunction, DensityFunction> done = new HashMap<>();

		private final CoreFloor coreFloor;

		private final CubeSettings settings;

		Rewrite(SeamLayout layout, CubeSettings settings, long seed) {
			this.settings = settings;
			NormalNoise noise = NormalNoise.create(RandomSource.create(seed ^ 0x636F7265706174L), PATCH_OCTAVE, 1.0, 1.0, 1.0);
			this.coreFloor = new CoreFloor(noise, 0.0, layout);
			this.layout = layout;
			this.surfaceNoiseRadius = layout.nether ? layout.radius + layout.openHeight / 2 : layout.radius;
		}

		@Override
		public DensityFunction apply(DensityFunction function) {
			DensityFunction result = this.done.get(function);
			if (result == null) {
				result = this.rewrite(function);
				this.done.put(function, result);
			}
			return result;
		}

		/** The climate shift and the land setting of the world, on the noise that each of them moves. */
		private DensityFunction withOptions(DensityFunction.NoiseHolder noise, DensityFunction surface) {
			if (noise.noiseData().is(Noises.CONTINENTALNESS)) {
				return this.layout.land() == 0 ? surface : new Land(surface, this.layout.land());
			}
			int hundredths = noise.noiseData().is(Noises.TEMPERATURE) ? this.settings.temperature()
				: noise.noiseData().is(Noises.VEGETATION) ? this.settings.humidity() : 0;
			return hundredths == 0 ? surface : DensityFunctions.add(surface, DensityFunctions.constant(hundredths / 100.0));
		}

		/** A cache around a function that goes by the surface point alone. Any other function stays as it is. */
		private DensityFunction cached(DensityFunction function) {
			return function instanceof SurfaceCache || !alongSurface(function)
				? function : new SurfaceCache(function, this.layout, this.surfaceNoiseRadius);
		}

		@Override
		public DensityFunction surfaceNoise(
			PlacedFunction.Noise noise, double scale, double shiftScale, DensityFunction shiftX, @Nullable DensityFunction shiftY, DensityFunction shiftZ,
			double min, double max
		) {
			DensityFunction y = this.shiftY(shiftX, shiftY == null ? DensityFunctions.zero() : shiftY);
			return new PlacedNoise(noise, scale, shiftScale, shiftX, y, shiftZ, min, max, this.layout, this.surfaceNoiseRadius);
		}

		@Override
		public boolean isAlongSurface(DensityFunction function) {
			return alongSurface(function);
		}

		@Override
		public DensityFunction atSurface(DensityFunction function) {
			return new AtSurface(function, this.layout, this.surfaceNoiseRadius);
		}

		@Override
		public DensityFunction atCube(DensityFunction function) {
			return new ToCube(function, this.layout);
		}

		@Override
		public DensityFunction inFaces(DensityFunction function) {
			return new FaceBlend(function, this.layout);
		}

		@Override
		public DensityFunction fromCube(DensityFunction function) {
			return new FromCube(function, this.layout);
		}

		@Override
		public DensityFunction height() {
			int limit = DimensionType.MAX_Y;
			return new RadialGradient(-limit, limit, -limit, limit, this.layout, false);
		}

		/** Vanilla shifts 2D noise along X and Z only. On the cube all three axes need a shift. */
		private DensityFunction shiftY(DensityFunction shiftX, DensityFunction shiftY) {
			DensityFunction input = shiftX instanceof SurfaceCache cache ? cache.input : shiftX;
			return input instanceof Shift x ? this.cached(new Shift(x.noise(), Direction.Axis.Y, this.layout, this.surfaceNoiseRadius)) : shiftY;
		}

		private DensityFunction rewrite(DensityFunction function) {
			return switch (function) {
				case PlacedFunction placed -> placed.cubism$onCube(this);
				case DensityFunctions.HolderHolder holder -> holder.function().value();
				case DensityFunctions.Marker marker when marker.type() == DensityFunctions.Marker.Type.FlatCache
					|| marker.type() == DensityFunctions.Marker.Type.Cache2D -> this.cached(marker.wrapped());
				case DensityFunctions.ShiftA shift -> new Shift(shift.offsetNoise(), Direction.Axis.X, this.layout, this.surfaceNoiseRadius);
				case DensityFunctions.ShiftB shift -> new Shift(shift.offsetNoise(), Direction.Axis.Z, this.layout, this.surfaceNoiseRadius);
				case DensityFunctions.ShiftedNoise noise when noise.yScale() == 0.0 -> {
					SurfaceNoise surface = new SurfaceNoise(
						noise.noise(), noise.xzScale(), noise.shiftX(), this.shiftY(noise.shiftX(), noise.shiftY()), noise.shiftZ(), this.layout, this.surfaceNoiseRadius
					);
					yield this.withOptions(noise.noise(), surface);
				}
				// The shifts read the storage position, so this noise must too.
				case DensityFunctions.ShiftedNoise noise -> new FaceBlend(noise, this.layout);
				case DensityFunctions.Noise noise when noise.yScale() == 0.0 -> new SurfaceNoise(
					noise.noise(), noise.xzScale(), DensityFunctions.zero(), DensityFunctions.zero(), DensityFunctions.zero(),
					this.layout, this.surfaceNoiseRadius
				);
				case DensityFunctions.Noise noise when noise.yScale() != noise.xzScale() -> new FaceBlend(noise, this.layout);
				case DensityFunctions.Noise noise -> new ToCube(noise, this.layout);
				case BlendedNoise noise -> new FaceBlend(noise, this.layout);
				case DensityFunctions.WeirdScaledSampler sampler -> new CubeSampler(sampler, this.layout);
				case DensityFunctions.YClampedGradient gradient -> new RadialGradient(
					gradient.fromY(), gradient.toY(), gradient.fromValue(), gradient.toValue(), this.layout,
					this.layout.nether && Math.max(gradient.fromY(), gradient.toY()) <= SQUARE_FLOOR_TOP
				);
				case DensityFunctions.MulOrAdd add when isBottomSlide(add) -> {
					// The slide over the world bottom is floor + gradient * (terrain - floor). Over a patch the floor is air.
					CoreFloor floor = this.coreFloor.over(add.argument());
					DensityFunctions.TwoArgumentSimpleFunction product = (DensityFunctions.TwoArgumentSimpleFunction) add.input();
					DensityFunction terrain = DensityFunctions.add(product.argument2(), DensityFunctions.constant(add.argument()));
					yield DensityFunctions.add(floor, DensityFunctions.mul(
						product.argument1(), DensityFunctions.add(terrain, DensityFunctions.mul(floor, DensityFunctions.constant(-1.0)))));
				}
				default -> function;
			};
		}
	}

	/**
	 * Whether a rewritten function takes nothing of the position but the surface point under it. A data pack or a mod can
	 * put anything in a cache, so a node that is not known here counts as one that takes more.
	 */
	private static boolean alongSurface(DensityFunction function) {
		boolean[] along = {true};
		function.mapAll(node -> {
			along[0] &= switch (node) {
				case SurfaceNoise noise -> true;
				case PlacedNoise noise -> true;
				case AtSurface surface -> true;
				case Shift shift -> true;
				case Land land -> true;
				case SurfaceCache cache -> true;
				case CubeNode other -> false;
				case DensityFunctions.TwoArgumentSimpleFunction sum -> true;
				case DensityFunctions.PureTransformer transformer -> true;
				case DensityFunctions.RangeChoice choice -> true;
				case DensityFunctions.Spline spline -> true;
				case DensityFunctions.HolderHolder holder -> true;
				case DensityFunctions.Marker marker -> marker.type() == DensityFunctions.Marker.Type.CacheOnce;
				default -> node.minValue() == node.maxValue() || node == DensityFunctions.blendAlpha() || node == DensityFunctions.blendOffset();
			};
			return node;
		});
		return along[0];
	}

	/** {@code NoiseRouterData.slide} over the bottom of the world, with its gradient already on the cube. */
	private static boolean isBottomSlide(DensityFunctions.MulOrAdd add) {
		return add.specificType() == DensityFunctions.MulOrAdd.Type.ADD && add.input() instanceof DensityFunctions.TwoArgumentSimpleFunction product
			&& product.type() == DensityFunctions.TwoArgumentSimpleFunction.Type.MUL && product.argument1() instanceof RadialGradient gradient
			&& gradient.fromY() == -64 && gradient.toY() == -40;
	}

	/** Where this noise is above the threshold, the bottom slide fades to air, and the bedrock cube is open to the caves. */
	private static final double PATCH_THRESHOLD = 0.22;
	private static final double PATCH_FADE = 0.1;
	private static final int PATCH_OCTAVE = -7;
	/** A bedrock face narrower than this gets finer patches, so that a small cube has some of each. */
	private static final double PATCH_MIN_FACE_WIDTH = 256.0;
	/** The density that the slide fades to in a patch. Positive is solid. */
	private static final double PATCH_DENSITY = -0.4;

	/**
	 * The density that the bottom slide fades to. It is the solid constant of vanilla, and in the patches of a noise it
	 * is {@link #PATCH_DENSITY}. The noise is read at the point of the bedrock cube under the position, so it is the same
	 * on every face, whole across a diagonal, and does not change with the height.
	 */
	private record CoreFloor(NormalNoise noise, double solid, SeamLayout layout) implements CubeNode {
		CoreFloor over(double solid) {
			return new CoreFloor(this.noise, solid, this.layout);
		}

		@Override
		public double compute(FunctionContext context) {
			FunctionContext cube = onCube(this.layout, context);
			int x = cube.blockX();
			int y = cube.blockY() - this.layout.centerY;
			int z = cube.blockZ();
			double half = this.layout.innerBedrockRadius + CoreCavern.BEDROCK_TOP;
			double scale = Math.max(1.0, PATCH_MIN_FACE_WIDTH / (2.0 * half));
			double k = scale * half / Math.max(1, Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))));
			double patch = Mth.clamp((this.noise.getValue(x * k, y * k, z * k) - PATCH_THRESHOLD) / PATCH_FADE, 0.0, 1.0);
			return this.solid + patch * (PATCH_DENSITY - this.solid);
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(this);
		}

		@Override
		public double minValue() {
			return Math.min(PATCH_DENSITY, this.solid);
		}

		@Override
		public double maxValue() {
			return Math.max(PATCH_DENSITY, this.solid);
		}
	}

	/** The bounds of continentalness, wide enough for the noise at both ends of the land setting. */
	private static final double LAND_BOUND = 4.0;

	/** Continentalness under -0.19 is sea, and over -0.11 is land. */
	private static final double ALL_SEA_CENTER = -0.62;
	private static final double ALL_SEA_TOP = -0.22;
	private static final double ALL_LAND_CENTER = 0.5;
	private static final double ALL_LAND_BOTTOM = 0.05;
	/** How much of the variation of the noise stays at the ends of the setting, so that the floor and the hills are not flat. */
	private static final double END_VARIATION = 0.4;

	/**
	 * Continentalness for the land setting, from -100 to 100. At an end every value is sea or land, with some of the
	 * variation of the noise, which also keeps deep and shallow sea. Between, the noise moves toward that end by the
	 * share of the setting, so that only the most inland ground stays land on a mostly sea cube.
	 */
	private static double landValue(double value, int land) {
		if (land == 0) {
			return value;
		}
		double end = land < 0
			? Math.min(ALL_SEA_TOP, value * END_VARIATION + ALL_SEA_CENTER)
			: Math.max(ALL_LAND_BOTTOM, value * END_VARIATION + ALL_LAND_CENTER);
		return Mth.lerp(Math.abs(land) / 100.0, value, end);
	}

	private record Land(DensityFunction input, int land) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			return landValue(this.input.compute(context), this.land);
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new Land(this.input.mapAll(visitor), this.land));
		}

		@Override
		public double minValue() {
			return -LAND_BOUND;
		}

		@Override
		public double maxValue() {
			return LAND_BOUND;
		}
	}

	/** The terrain of a flat cube: the depth under the cube surface. */
	private record FlatGround(SeamLayout layout) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			return this.layout.inRegion(context.blockX(), context.blockZ())
				? this.layout.depthAt(context.blockX(), context.blockY(), context.blockZ()) : -1.0;
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(this);
		}

		@Override
		public double minValue() {
			return -1.0E7;
		}

		@Override
		public double maxValue() {
			return 1.0E7;
		}
	}

	private static DensityFunction.FunctionContext onCube(SeamLayout layout, DensityFunction.FunctionContext context) {
		int[] cube = new int[3];
		layout.toCube(layout.faceIndexAt(context.blockX()), context.blockX(), context.blockY(), context.blockZ(), cube);
		return new DensityFunction.SinglePointContext(cube[0], cube[1], cube[2]);
	}

	/** The point of the rounded cube surface under a storage position, relative to the cube center. */
	private static double[] surfacePoint(SeamLayout layout, int radius, DensityFunction.FunctionContext context) {
		DensityFunction.FunctionContext cube = onCube(layout, context);
		double[] surface = new double[3];
		CubePlanetMath.roundedCubeSurfacePoint(cube.blockX(), cube.blockY() - layout.centerY, cube.blockZ(), radius, layout.edgeRounding(), surface);
		return surface;
	}

	/** A node made here. It has no codec, because a router on the cube is never saved. */
	private interface CubeNode extends DensityFunction {
		@Override
		default void fillArray(double[] values, ContextProvider provider) {
			provider.fillAllDirectly(values, this);
		}

		@Override
		default KeyDispatchDataCodec<? extends DensityFunction> codec() {
			throw new UnsupportedOperationException("A cube density function cannot be encoded");
		}
	}

	/**
	 * Keeps the last value of a function that goes by the surface point. The point is the same for a whole column but near
	 * an edge, and the generator reads a column many times.
	 */
	private static final class SurfaceCache implements CubeNode {
		private record Last(double x, double y, double z, double value) {}

		private final DensityFunction input;
		private final SeamLayout layout;
		private final int radius;
		/** Each noise chunk looks its nodes up by hash, and these hold the largest trees of the router. */
		private final int hash;
		/** Threads share the router. The entry does not change, so a race only computes a value again. */
		private @Nullable Last last;

		SurfaceCache(DensityFunction input, SeamLayout layout, int radius) {
			this.input = input;
			this.layout = layout;
			this.radius = radius;
			this.hash = 31 * input.hashCode() + radius;
		}

		@Override
		public double compute(FunctionContext context) {
			double[] surface = surfacePoint(this.layout, this.radius, context);
			Last known = this.last;
			if (known != null && known.x == surface[0] && known.y == surface[1] && known.z == surface[2]) {
				return known.value;
			}
			double value = this.input.compute(context);
			this.last = new Last(surface[0], surface[1], surface[2], value);
			return value;
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new SurfaceCache(this.input.mapAll(visitor), this.layout, this.radius));
		}

		@Override
		public double minValue() {
			return this.input.minValue();
		}

		@Override
		public double maxValue() {
			return this.input.maxValue();
		}

		@Override
		public boolean equals(Object other) {
			return this == other || other instanceof SurfaceCache cache && cache.hash == this.hash && cache.radius == this.radius
				&& cache.layout == this.layout && cache.input.equals(this.input);
		}

		@Override
		public int hashCode() {
			return this.hash;
		}
	}

	private record SurfaceNoise(
		DensityFunction.NoiseHolder noise, double scale, DensityFunction shiftX, DensityFunction shiftY, DensityFunction shiftZ,
		SeamLayout layout, int radius
	) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			double[] surface = surfacePoint(this.layout, this.radius, context);
			return this.noise.getValue(
				surface[0] * this.scale + this.shiftX.compute(context),
				surface[1] * this.scale + this.shiftY.compute(context),
				surface[2] * this.scale + this.shiftZ.compute(context)
			);
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new SurfaceNoise(
				visitor.visitNoise(this.noise), this.scale, this.shiftX.mapAll(visitor), this.shiftY.mapAll(visitor),
				this.shiftZ.mapAll(visitor), this.layout, this.radius
			));
		}

		@Override
		public double minValue() {
			return -this.maxValue();
		}

		@Override
		public double maxValue() {
			return this.noise.maxValue();
		}
	}

	/** {@link SurfaceNoise} with the noise of another mod. */
	private record PlacedNoise(
		PlacedFunction.Noise noise, double scale, double shiftScale, DensityFunction shiftX, DensityFunction shiftY, DensityFunction shiftZ,
		double minValue, double maxValue, SeamLayout layout, int radius
	) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			double[] surface = surfacePoint(this.layout, this.radius, context);
			return this.noise.cubism$sample(
				surface[0] * this.scale + this.shiftX.compute(context) * this.shiftScale,
				surface[1] * this.scale + this.shiftY.compute(context) * this.shiftScale,
				surface[2] * this.scale + this.shiftZ.compute(context) * this.shiftScale
			);
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new PlacedNoise(
				this.noise, this.scale, this.shiftScale, this.shiftX.mapAll(visitor), this.shiftY.mapAll(visitor), this.shiftZ.mapAll(visitor),
				this.minValue, this.maxValue, this.layout, this.radius
			));
		}
	}

	/** See {@link PlacedFunction.Placer#atSurface}. */
	private record AtSurface(DensityFunction input, SeamLayout layout, int radius) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			double[] surface = surfacePoint(this.layout, this.radius, context);
			return this.input.compute(new SinglePointContext(
				Mth.floor(surface[0]), Mth.floor(surface[1]) + this.layout.centerY, Mth.floor(surface[2])
			));
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new AtSurface(this.input.mapAll(visitor), this.layout, this.radius));
		}

		@Override
		public double minValue() {
			return this.input.minValue();
		}

		@Override
		public double maxValue() {
			return this.input.maxValue();
		}
	}

	/** See {@link PlacedFunction.Placer#fromCube}. */
	private record FromCube(DensityFunction input, SeamLayout layout) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			int face = this.layout.ownerFace(context.blockX(), context.blockY(), context.blockZ());
			int[] storage = new int[3];
			this.layout.toStorage(face, context.blockX(), context.blockY(), context.blockZ(), storage);
			return this.input.compute(new SinglePointContext(storage[0], storage[1], storage[2]));
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new FromCube(this.input.mapAll(visitor), this.layout));
		}

		@Override
		public double minValue() {
			return this.input.minValue();
		}

		@Override
		public double maxValue() {
			return this.input.maxValue();
		}
	}

	private record Shift(DensityFunction.NoiseHolder noise, Direction.Axis axis, SeamLayout layout, int radius) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			double[] surface = surfacePoint(this.layout, this.radius, context);
			double x = surface[0] * 0.25;
			double y = surface[1] * 0.25;
			double z = surface[2] * 0.25;
			return 4.0 * switch (this.axis) {
				case X -> this.noise.getValue(x, y, z);
				case Y -> this.noise.getValue(y, z, x);
				case Z -> this.noise.getValue(z, x, y);
			};
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new Shift(visitor.visitNoise(this.noise), this.axis, this.layout, this.radius));
		}

		@Override
		public double minValue() {
			return -this.maxValue();
		}

		@Override
		public double maxValue() {
			return this.noise.maxValue() * 4.0;
		}
	}

	private record ToCube(DensityFunction input, SeamLayout layout) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			return this.input.compute(onCube(this.layout, context));
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new ToCube(this.input.mapAll(visitor), this.layout));
		}

		@Override
		public double minValue() {
			return this.input.minValue();
		}

		@Override
		public double maxValue() {
			return this.input.maxValue();
		}
	}

	private record FaceBlend(DensityFunction input, SeamLayout layout) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			int[] cube = new int[3];
			this.layout.toCube(this.layout.faceIndexAt(context.blockX()), context.blockX(), context.blockY(), context.blockZ(), cube);
			int[] relative = {cube[0], cube[1] - this.layout.centerY, cube[2]};
			int largest = Math.max(Math.abs(relative[0]), Math.max(Math.abs(relative[1]), Math.abs(relative[2])));
			int[] storage = new int[3];
			double sum = 0.0;
			int weights = 0;
			for (int axis = 0; axis < 3; axis++) {
				int weight = BLEND - (largest - Math.abs(relative[axis]));
				if (weight <= 0) {
					continue;
				}
				Direction face = Direction.fromAxisAndDirection(
					Direction.Axis.VALUES[axis], relative[axis] >= 0 ? Direction.AxisDirection.POSITIVE : Direction.AxisDirection.NEGATIVE
				);
				this.layout.toStorage(SeamLayout.indexOf(face), cube[0], cube[1], cube[2], storage);
				sum += weight * this.input.compute(new SinglePointContext(storage[0], storage[1], storage[2]));
				weights += weight;
			}
			return sum / weights;
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new FaceBlend(this.input.mapAll(visitor), this.layout));
		}

		@Override
		public double minValue() {
			return this.input.minValue();
		}

		@Override
		public double maxValue() {
			return this.input.maxValue();
		}
	}

	/** The cave sampler of vanilla: its input is computed in storage, and its own noise is read on the cube. */
	private record CubeSampler(DensityFunctions.WeirdScaledSampler sampler, SeamLayout layout) implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			return this.sampler.transform(onCube(this.layout, context), this.sampler.input().compute(context));
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(new CubeSampler(
				new DensityFunctions.WeirdScaledSampler(
					this.sampler.input().mapAll(visitor), visitor.visitNoise(this.sampler.noise()), this.sampler.rarityValueMapper()
				),
				this.layout
			));
		}

		@Override
		public double minValue() {
			return this.sampler.minValue();
		}

		@Override
		public double maxValue() {
			return this.sampler.maxValue();
		}
	}

	private record RadialGradient(int fromY, int toY, double fromValue, double toValue, SeamLayout layout, boolean squareFloor)
		implements CubeNode {
		@Override
		public double compute(FunctionContext context) {
			SeamLayout layout = this.layout;
			DensityFunction.FunctionContext cube = onCube(layout, context);
			int x = cube.blockX();
			int y = cube.blockY() - layout.centerY;
			int z = cube.blockZ();
			double height = this.squareFloor
				? Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) - layout.radius
				: CubePlanetMath.roundedCubeDistance(x, y, z, layout.radius, layout.edgeRounding());
			// The crust down to the inner bedrock takes the 128 vanilla heights below the surface, band by band.
			int core = layout.radius - layout.innerBedrockRadius;
			double vanillaY = height >= 0.0 ? layout.surfaceY + height
				: height <= -core ? layout.surfaceY - 128.0
				: layout.surfaceY - CubePlanetMath.vanillaDepth((float) -height, layout.deepslateDepth, core);
			return Mth.clampedMap(vanillaY, this.fromY, this.toY, this.fromValue, this.toValue);
		}

		@Override
		public DensityFunction mapAll(Visitor visitor) {
			return visitor.apply(this);
		}

		@Override
		public double minValue() {
			return Math.min(this.fromValue, this.toValue);
		}

		@Override
		public double maxValue() {
			return Math.max(this.fromValue, this.toValue);
		}
	}
}

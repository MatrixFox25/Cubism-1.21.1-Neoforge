package dev.cubism.time;

import dev.cubism.CubismMod;
import dev.cubism.compat.sable.Ships;
import dev.cubism.cube.SeamLayout;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;

import java.util.function.Supplier;

/**
 * One sun for the whole cube. The cube turns once a day about its diagonal (1, 1, 1) under a fixed sun, so every face
 * gets the same day, shifted in time: noon on UP is 4000 ticks after noon on WEST, and DOWN has midnight then. Each
 * face reads the vanilla time of day at its own local time, so the sky, light, mobs and beds follow the local sun.
 * The sun of a face rises and sets at the vanilla times, but stands 54.7 degrees high at noon, not overhead.
 */
public final class CubeTime {
	public static final int DAY_TICKS = 24000;
	private static final int NOON = 6000;
	/**
	 * Over this many blocks before an edge, the local time blends toward the time of the neighbor face. It is half way
	 * at the diagonal, where the camera crosses, so the sky has no step there.
	 */
	public static final int EDGE_BLEND = 32;
	/**
	 * Near the two corners on the axis, the sun circles the horizon, and the angle of a position around the axis gives a
	 * time that runs through the whole day in a few blocks. Where the sun stays lower than this at its highest, as a
	 * sine, the time follows the height of the sun instead, as if it rose this high. Right at the corners that is
	 * twilight all day. Same in the air.fsh shader, CubeShaderPatch and CubeSky.
	 */
	private static final double CORNER_REACH = 0.5;
	/** Over this many blocks above the top of the stratosphere, the light goes from that of the local time to full sunlight. */
	private static final double SUNLIGHT_SPAN = 256.0;
	/** Local times closer than this share one sky darkening value per tick. */
	private static final int DARKEN_STEP = 20;

	// The sun moves from U toward V in the plane normal to the axis. U is where the sun stands at noon on UP.
	private static final double[] AXIS = {1.0 / Math.sqrt(3.0), 1.0 / Math.sqrt(3.0), 1.0 / Math.sqrt(3.0)};
	private static final double[] U = {-1.0 / Math.sqrt(6.0), 2.0 / Math.sqrt(6.0), -1.0 / Math.sqrt(6.0)};
	private static final double[] V = {-1.0 / Math.sqrt(2.0), 0.0, 1.0 / Math.sqrt(2.0)};

	/** The offset of what ticks now. The two levels of a single player game tick on their own threads. */
	private static final ThreadLocal<int[]> TICKING_OFFSET = ThreadLocal.withInitial(() -> new int[1]);

	private CubeTime() {}

	/**
	 * Ticks to add to the clock for the local time at a storage position, at a clock time. The time follows the direction
	 * of the rounded cube surface under the position, which is the face normal except near the edges.
	 */
	public static int offsetTicks(SeamLayout layout, double clockTicks, double x, double y, double z) {
		int face = layout.regionOfX(Mth.floor(x));
		double[] e = surfaceNormal(layout, x, y, z);
		double ex = e[0], ey = e[1], ez = e[2];
		int[] m = layout.rotation(face);
		double nx = m[0] * ex + m[1] * ey + m[2] * ez;
		double ny = m[3] * ex + m[4] * ey + m[5] * ez;
		double nz = m[6] * ex + m[7] * ey + m[8] * ez;
		double u = nx * U[0] + ny * U[1] + nz * U[2];
		double v = nx * V[0] + ny * V[1] + nz * V[2];
		double phase = Math.atan2(v, u);
		double offset = -phase / (2.0 * Math.PI) * DAY_TICKS;
		double reach = Math.sqrt((u * u + v * v) / (nx * nx + ny * ny + nz * nz));
		if (reach < CORNER_REACH) {
			// The height of the sun is reach * cos(fromNoon). The time with the same height, if the sun rose to CORNER_REACH.
			double fromNoon = Math.toRadians(Mth.wrapDegrees((clockTicks + offset - NOON) / DAY_TICKS * 360.0));
			double local = Math.copySign(Math.acos(reach / CORNER_REACH * Math.cos(fromNoon)), fromNoon);
			offset += (local - fromNoon) / (2.0 * Math.PI) * DAY_TICKS;
		}
		return (int) Math.round(offset);
	}

	/** The time of the day clock of a level, in ticks. */
	public static long clockTicks(Level level) {
		return level.getLevelData().getDayTime();
	}

	/**
	 * The direction of the rounded cube surface under a position, in the storage frame of the position's face. It is not
	 * normalized. The sun is above the horizon of a position exactly when it is on this side of the plane normal to it.
	 */
	public static double[] surfaceNormal(SeamLayout layout, double x, double y, double z) {
		int face = layout.regionOfX(Mth.floor(x));
		// A Nether of a small cube can be narrower than the blend; there the whole face blends.
		double inner = Math.max(0.0, layout.radius - EDGE_BLEND);
		// The center of the cube is the center of a block, as in SeamLayout.crossingFace. From the block corner, the two
		// faces of an edge would put it half a block apart, a step of about 25 ticks at each crossing.
		double ex = beyond(x - layout.offsetX(face) - 0.5, inner);
		double ey = beyond(y - layout.centerY - 0.5, inner);
		double ez = beyond(z - 0.5, inner);
		if (ex == 0.0 && ey == 0.0 && ez == 0.0) {
			ey = 1.0;
		}
		return new double[] {ex, ey, ez};
	}

	/**
	 * How far a position is out in the sunlight, which has no night and no weather: 0 up to the top of the stratosphere, so
	 * everything that can be built has the light of the local time, and 1 well above it.
	 */
	public static float sunlight(SeamLayout layout, double x, double y, double z) {
		double[] e = surfaceNormal(layout, x, y, z);
		double height = Math.sqrt(e[0] * e[0] + e[1] * e[1] + e[2] * e[2]) - Math.min(EDGE_BLEND, layout.radius);
		double above = height - (layout.stratosphereTop() - layout.radius);
		return (float) Mth.smoothstep(Mth.clamp(above / SUNLIGHT_SPAN, 0.0, 1.0));
	}

	private static double beyond(double value, double limit) {
		return value - Mth.clamp(value, -limit, limit);
	}

	/**
	 * The rotation from the sky frame of vanilla, where the sun is at +Y, into the storage frame of a face. The stars
	 * keep their place relative to the sun, and the moon is opposite to it.
	 */
	public static Matrix3f celestial(SeamLayout layout, int face, double ticks) {
		double[] sun = sunDirection(ticks);
		double[] side = new double[3];
		side[0] = sun[1] * AXIS[2] - sun[2] * AXIS[1];
		side[1] = sun[2] * AXIS[0] - sun[0] * AXIS[2];
		side[2] = sun[0] * AXIS[1] - sun[1] * AXIS[0];
		// A cube direction goes into the face frame with the transpose of the face rotation.
		int[] m = layout.rotation(face);
		Matrix3f result = new Matrix3f();
		for (int row = 0; row < 3; row++) {
			result.setRowColumn(row, 0, (float) (m[row] * side[0] + m[3 + row] * side[1] + m[6 + row] * side[2]));
			result.setRowColumn(row, 1, (float) (m[row] * sun[0] + m[3 + row] * sun[1] + m[6 + row] * sun[2]));
			result.setRowColumn(row, 2, (float) (m[row] * AXIS[0] + m[3 + row] * AXIS[1] + m[6 + row] * AXIS[2]));
		}
		return result;
	}

	/** The direction from the cube toward the sun at a clock time, in cube coordinates. */
	public static double[] sunDirection(double ticks) {
		double angle = (ticks - NOON) / DAY_TICKS * 2.0 * Math.PI;
		double[] sun = new double[3];
		for (int i = 0; i < 3; i++) {
			sun[i] = Math.cos(angle) * U[i] + Math.sin(angle) * V[i];
		}
		return sun;
	}

	/** Ticks until the next local morning at a position, when sleepers wake. */
	public static int ticksToMorning(SeamLayout layout, long clockTicks, Vec3 pos) {
		return Math.floorMod(-(clockTicks + offsetTicks(layout, clockTicks, pos.x, pos.y, pos.z)), DAY_TICKS);
	}

	/** Sleepers wake at the dawn of their own face. With sleepers on more than one face, the first one decides. -1 off a cube or with no sleeper. */
	public static int ticksToSleeperMorning(ServerLevel level, long clockTicks) {
		SeamLayout layout = SeamLayout.of(level);
		ServerPlayer sleeper = level.players().stream().filter(ServerPlayer::isSleeping).findFirst().orElse(null);
		if (layout == null || sleeper == null) {
			return -1;
		}
		return ticksToMorning(layout, clockTicks, sleeper.position());
	}

	/** Gives a cube level its local time. Any other level keeps the time of vanilla. */
	public static void attach(Level level) {
		if (CubismMod.isCubeOverworld(level.dimensionTypeRegistration())) {
			((CubeTimeLevel) level).cubism$setCubeTime(new State(level));
		}
	}

	/** The time of day of a level as {@link Level#getTimeOfDay} gives it, at the local time that the state holds now. */
	public static float timeOfDay(Level level, State state) {
		long clock = clockTicks(level);
		return level.dimensionType().timeOfDay(state.forced ? state.forcedTicks : clock + state.offset);
	}

	/**
	 * The day time for the schedule of a villager that ticks now. Vanilla passes the time of the clock from several
	 * places, so it is moved where all of them meet.
	 */
	public static long scheduleTime(long dayTime) {
		return dayTime + TICKING_OFFSET.get()[0];
	}

	/** Holds the local time of the client at a position, for the sky, the fog and the light until the next frame. */
	public static void setView(Level level, Vec3 pos) {
		State state = ((CubeTimeLevel) level).cubism$cubeTime();
		SeamLayout layout = state == null ? null : SeamLayout.of(level);
		if (layout != null) {
			state.offset = offsetTicks(layout, clockTicks(level), pos.x, pos.y, pos.z);
			state.sunlight = sunlight(layout, pos.x, pos.y, pos.z);
		}
	}

	/** Runs an action with the sky darkening of the level at the local time of a position. */
	public static void at(Level level, double x, double y, double z, Runnable action) {
		at(level, x, y, z, () -> {
			action.run();
			return null;
		});
	}

	/**
	 * Runs an action with the sky darkening of the level at the local time of a position. Vanilla reads one darkening
	 * value for the whole level in many places without a position, such as {@code isBrightOutside} in mob goals, so
	 * the level holds the local value while the entity, chunk or block entity ticks.
	 */
	public static <T> T at(Level level, double x, double y, double z, Supplier<T> action) {
		CubeTimeLevel access = (CubeTimeLevel) level;
		State state = access.cubism$cubeTime();
		SeamLayout layout = state == null ? null : SeamLayout.of(level);
		if (layout == null) {
			return action.get();
		}
		int previous = access.cubism$skyDarken();
		int previousOffset = state.offset;
		int[] ticking = TICKING_OFFSET.get();
		int previousTicking = ticking[0];
		Vec3 at = Ships.inWorld(level, layout, new Vec3(x, y, z));
		int offset = offsetTicks(layout, clockTicks(level), at.x, at.y, at.z);
		access.cubism$setSkyDarken(state.darken(offset));
		state.offset = offset;
		ticking[0] = offset;
		try {
			return action.get();
		} finally {
			access.cubism$setSkyDarken(previous);
			state.offset = previousOffset;
			ticking[0] = previousTicking;
		}
	}

	/** The sky darkening at the local time of a position, as {@link Level#getSkyDarken} gives it in vanilla. */
	public static int darkenAt(Level level, double x, double y, double z) {
		State state = ((CubeTimeLevel) level).cubism$cubeTime();
		SeamLayout layout = state == null ? null : SeamLayout.of(level);
		return layout == null ? level.getSkyDarken() : state.darken(offsetTicks(layout, clockTicks(level), x, y, z));
	}

	public static final class State {
		private final Level level;
		/** Added to the clock where vanilla asks for the time of day. On the server it is zero outside {@link #at}, on the client it is the one of the view. */
		private int offset;
		/** How far the view of the client is out in the sunlight. */
		private float sunlight;
		private final Int2IntOpenHashMap darkenByOffset = new Int2IntOpenHashMap();
		private long darkenTick = Long.MIN_VALUE;
		/** When set, the time of day is this local time. Set only inside {@link #sampleAt}. */
		private long forcedTicks;
		private boolean forced;

		State(Level level) {
			this.level = level;
		}

		public int offset() {
			return this.offset;
		}

		public float sunlight() {
			return this.sunlight;
		}

		/** Runs an action as if the view were this far out in the sunlight. */
		public void withSunlight(float share, Runnable action) {
			float previous = this.sunlight;
			this.sunlight = share;
			try {
				action.run();
			} finally {
				this.sunlight = previous;
			}
		}

		/** Reads colors and light as they are at one local time of day. */
		public <T> T sampleAt(long ticks, Supplier<T> action) {
			long previousTicks = this.forcedTicks;
			boolean previous = this.forced;
			this.forcedTicks = ticks;
			this.forced = true;
			try {
				return action.get();
			} finally {
				this.forcedTicks = previousTicks;
				this.forced = previous;
			}
		}

		private int darken(int offset) {
			if (this.level.getGameTime() != this.darkenTick) {
				this.darkenTick = this.level.getGameTime();
				this.darkenByOffset.clear();
			}
			int key = Math.floorMod(Math.round(offset / (float) DARKEN_STEP) * DARKEN_STEP, DAY_TICKS);
			return this.darkenByOffset.computeIfAbsent(key, k -> {
				// The body of Level.updateSkyBrightness.
				double rain = 1.0 - this.level.getRainLevel(1.0F) * 5.0F / 16.0;
				double thunder = 1.0 - this.level.getThunderLevel(1.0F) * 5.0F / 16.0;
				float time = this.level.dimensionType().timeOfDay(clockTicks(this.level) + k);
				double day = 0.5 + 2.0 * Mth.clamp((double) Mth.cos(time * (float) (Math.PI * 2.0)), -0.25, 0.25);
				return (int) ((1.0 - day * rain * thunder) * 11.0);
			});
		}
	}
}

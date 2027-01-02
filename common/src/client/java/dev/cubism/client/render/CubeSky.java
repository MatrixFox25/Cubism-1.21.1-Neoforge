package dev.cubism.client.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.CubicSampler;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.CubeShaderPatch;
import dev.cubism.client.compat.iris.IrisLink;
import dev.cubism.time.CubeTime;
import dev.cubism.time.CubeTimeLevel;
import dev.cubism.cube.SeamLayout;
import org.jspecify.annotations.Nullable;

/**
 * The air of the cube: a shell around the rounded cube, thick at the ground and thin at the build limit. The shader
 * walks each view ray through the shell. Every bit of air on the ray has the vanilla sky and fog color of the time
 * that the sun gives it there, so the sky over a neighbor face shows the day or night of that face. Where the ray
 * leaves the shell, space with its stars shows through.
 *
 * <p>Vanilla tints the fog with the sunrise and sunset glow when the camera looks toward the sun. That look changes
 * with the face the camera is on, so here each bit of air gets the glow toward the sun on its own horizon.
 *
 * <p>The colors come from a table of the vanilla timeline over one day, sampled each frame at the camera, so biome
 * and weather change them as in vanilla. All state here is used on the render thread only.
 */
public final class CubeSky {
	private static final int TABLE_SIZE = 96;

	/** Set by the client entry of the loader once the shaders are loaded. */
	private static @Nullable ShaderInstance airShader;
	private static @Nullable ShaderInstance blitShader;
	private static @Nullable ShaderInstance planetShader;

	private static @Nullable VertexBuffer box;
	private static @Nullable DynamicTexture table;
	private static @Nullable TextureTarget airTarget;
	private static boolean airReady;
	// The colors of the table change at most once a tick. 96 times 4 attribute samples each frame were 7% of the
	// render thread (#19).
	private static long tableTick = Long.MIN_VALUE;
	private static float tableOrbit;
	private static @Nullable ClientLevel tableLevel;
	private static boolean active;
	private static final Matrix4f FRAME = new Matrix4f();
	private static final Vector3f SUN = new Vector3f();
	private static float radius;
	/** The air turns from the one of the face under the camera to the one of the whole planet over this height range. */
	private static final double ORBIT_START = 64.0;
	private static final double ORBIT_SPAN = 400.0;
	/** 0 on the ground, 1 well above the air: how much the sky is that of the planet seen from afar. */
	private static float orbit;
	/** The sky fog distance of the overworld in 26.3, the same wherever the camera is. */
	private static final float PLANET_SKY_END = 512.0F;
	/** 0 below the top of the stratosphere, 1 {@link #FOG_CLEAR_SPAN} blocks above it or near the side limit to space: how far the weather is cleared. */
	private static float fogClear;
	/** Less than the height over the stratosphere where the camera goes to space (SeamLayout), which has no weather. */
	private static final double FOG_CLEAR_SPAN = 20.0;
	private static double sq(double v) {
		return v * v;
	}
	private static float starMax;
	private static float moonBrightness;

	/** The view of the planet by another mod, see {@link SpaceView}, and how much of it shows in this frame. */
	private static @Nullable SpaceView spaceView;
	private static float spaceShare;

	private static @Nullable Matrix3f celestial;
	private static final Matrix3f TILT = new Matrix3f();
	private static final Vector3f SURFACE_UP = new Vector3f(0.0F, 1.0F, 0.0F);
	private static final Matrix4f CUBE_FROM_FEET = new Matrix4f();
	private static final Vector3f LAST_CUBE_CAMERA = new Vector3f();
	private static final Vector2f PLANE_SCROLL = new Vector2f();
	private static final Vector3f VIEW_UP = new Vector3f(0.0F, 1.0F, 0.0F);
	private static boolean innerView;
	private static boolean cubeLevel;
	private static float core;
	/** The sky color of the full day at the camera, the brightest of the day. */
	private static final Vector3f DAY_SKY = new Vector3f();
	/** The brightest channel of {@link #DAY_SKY}. */
	private static float daySkyMax = 1.0E-4F;
	private static float centerY;

	private CubeSky() {}

	/** The sky frame in the camera face from the last extract, whose columns are the side, the sun and the axis of the sun. */
	public static @Nullable Matrix3f celestial() {
		return celestial;
	}

	/**
	 * The sky frame for shader packs that place the sun around +Y of the face frame. That up turns a quarter turn at an
	 * edge, so the frame is tilted until the surface normal under the camera is +Y. The elevation of the sun then agrees
	 * with the local time, but the sun turns in view where the camera crosses an edge.
	 */
	public static @Nullable Matrix3f tiltedCelestial() {
		return celestial == null ? null : new Matrix3f(TILT).mul(celestial);
	}

	/** How far along the ground the shadow map of a pack reaches at most, past the farthest shadow distance of the presets. */
	private static final float SHADOW_REACH = 256.0F;
	private static final float REACH_STEP = 8.0F;
	private static final int REACH_DIRECTIONS = 8;

	/**
	 * Which light a patched shader pack casts its one shadow map from: +1 for the sun, -1 for the moon opposite it. The pack
	 * lights each point by its own time of day, and a point lit by the other light than the map reads no shadows. Sunlight
	 * without shadows is a harsh glare, while moonlight without them hardly shows. So the map stays with the sun while any
	 * ground within its reach is lit by the sun. Near an edge that is ground on the next face, which can have day while
	 * the camera has night.
	 */
	public static float shadowLightSign() {
		if (celestial == null) {
			return 1.0F;
		}
		Vector3f sun = celestial.getColumn(1, new Vector3f());
		Vector3f axis = celestial.getColumn(2, new Vector3f());
		if (packLightIsSun(sun, axis, SURFACE_UP)) {
			return 1.0F;
		}
		// Walk away from the camera over the rounded shell at the height of the camera, in the directions around it.
		Matrix3f cubeFromFace = CUBE_FROM_FEET.get3x3(new Matrix3f());
		Matrix3f faceFromCube = new Matrix3f(cubeFromFace).transpose();
		Vector3f camera = CUBE_FROM_FEET.getTranslation(new Vector3f());
		Vector3f up = cubeFromFace.transform(new Vector3f(SURFACE_UP));
		float height = Math.max(camera.distance(clampToCore(camera)), 1.0F);
		Vector3f first = up.cross(Math.abs(up.y) < 0.9F ? new Vector3f(0.0F, 1.0F, 0.0F) : new Vector3f(1.0F, 0.0F, 0.0F), new Vector3f()).normalize();
		Vector3f second = up.cross(first, new Vector3f());
		Vector3f point = new Vector3f();
		Vector3f direction = new Vector3f();
		Vector3f normal = new Vector3f();
		Vector3f faceNormal = new Vector3f();
		for (int i = 0; i < REACH_DIRECTIONS; i++) {
			double angle = i * 2.0 * Math.PI / REACH_DIRECTIONS;
			point.set(camera);
			direction.set(first).mul((float) Math.cos(angle)).fma((float) Math.sin(angle), second);
			for (float walked = REACH_STEP; walked <= SHADOW_REACH; walked += REACH_STEP) {
				point.fma(REACH_STEP, direction);
				Vector3f base = clampToCore(point);
				normal.set(point).sub(base).normalize();
				point.set(base).fma(height, normal);
				direction.fma(-direction.dot(normal), normal).normalize();
				if (packLightIsSun(sun, axis, faceFromCube.transform(normal, faceNormal))) {
					return 1.0F;
				}
			}
		}
		return -1.0F;
	}

	private static Vector3f clampToCore(Vector3f point) {
		return new Vector3f(Mth.clamp(point.x, -core, core), Mth.clamp(point.y, -core, core), Mth.clamp(point.z, -core, core));
	}

	/**
	 * Whether the pack lights ground with this up by the sun rather than the moon, in the face frame of the camera. It
	 * takes the time of day as cubismSunAngle and the timeAngle of the pack do. The pack turns its light over about 12
	 * degrees past sunset and before sunrise, not at the horizon.
	 */
	private static boolean packLightIsSun(Vector3f sun, Vector3f axis, Vector3f up) {
		double axial = axis.dot(up);
		double local = Math.acos(Mth.clamp(sun.dot(up) / Math.max(Math.sqrt(Math.max(1.0 - axial * axial, 0.0)), 0.5), -1.0, 1.0));
		if (sun.dot(axis.cross(up, new Vector3f())) < 0.0F) {
			local = -local;
		}
		double d = Mth.frac(local / (2.0 * Math.PI));
		double sunAngle = Mth.frac((2.0 * d + 0.5 - Math.cos(d * Math.PI) * 0.5) / 3.0 + 0.25);
		double tAmin = Mth.frac(sunAngle - 0.033333333);
		double tAlin = tAmin < 0.433333333 ? tAmin * 1.15384615385 : tAmin * 0.882352941176 + 0.117647058824;
		double hA = tAlin > 0.5 ? 1.0 : 0.0;
		double tAfrc = Mth.frac(tAlin * 2.0);
		double tAfrs = tAfrc * tAfrc * (3.0 - 2.0 * tAfrc);
		double tAmix = hA < 0.5 ? 0.3 : -0.1;
		double timeAngle = (tAfrc * (1.0 - tAmix) + tAfrs * tAmix + hA) * 0.5;
		return timeAngle < 0.5325 || timeAngle > 0.9675;
	}

	public static void setCelestial(@Nullable Matrix3f frame) {
		celestial = frame;
	}

	/** The unit surface normal under the camera, in the face frame of the camera. */
	public static Vector3f surfaceUp() {
		return SURFACE_UP;
	}

	/**
	 * Sets the surface normal at a point of the camera face. It is set in every level, also where the cube has no sun,
	 * as the Nether shaders read it. Off the cube it is straight up.
	 */
	public static void setSurfaceUp(@Nullable SeamLayout layout, Vec3 body) {
		if (layout == null) {
			SURFACE_UP.set(0.0F, 1.0F, 0.0F);
			return;
		}
		double[] up = CubeTime.surfaceNormal(layout, body.x, body.y, body.z);
		SURFACE_UP.set((float) up[0], (float) up[1], (float) up[2]).normalize();
	}

	/**
	 * Sets the turn from the frame of the camera face to the one of the cube, the camera in the cube frame, and the up of
	 * the view. It is set in every cube level, as the Nether shaders read it.
	 */
	public static void setCubeFrame(SeamLayout layout, Vec3 camera, Vector3fc viewUp) {
		cubeLevel = true;
		VIEW_UP.set(viewUp);
		int face = layout.regionOfX(Mth.floor(camera.x));
		int[] m = layout.rotation(face);
		FRAME.identity();
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 3; column++) {
				FRAME.setRowColumn(row, column, m[row * 3 + column]);
			}
		}
		// About the center of the cube, which is the center of a block (see CubeTime.surfaceNormal).
		double x = camera.x - layout.offsetX(face) - 0.5;
		double y = camera.y - layout.centerY - 0.5;
		double z = camera.z - 0.5;
		Vector3f cube = new Vector3f((float) (m[0] * x + m[1] * y + m[2] * z), (float) (m[3] * x + m[4] * y + m[5] * z), (float) (m[6] * x + m[7] * y + m[8] * z));
		FRAME.setColumn(3, new Vector4f(cube, 1.0F));
		CUBE_FROM_FEET.set(FRAME);
		// The step of the camera, in the frame turned so that the up of the view is y. That frame turns smoothly over an
		// edge, while the frame of the camera face turns at once at a crossing. A jump of a teleport does not count.
		if (innerView) {
			return;
		}
		Vector3f step = cube.sub(LAST_CUBE_CAMERA, new Vector3f());
		if (step.lengthSquared() < 16.0F * 16.0F) {
			FRAME.get3x3(new Matrix3f()).transpose().transform(step);
			new Quaternionf().rotationTo(VIEW_UP, new Vector3f(0.0F, 1.0F, 0.0F)).transform(step);
			PLANE_SCROLL.add(step.x, step.z);
		}
		LAST_CUBE_CAMERA.set(cube);
	}

	/**
	 * How far the camera went over the ground, in the frame turned so that the up of the view is y. Effects of a shader
	 * pack that lie on a plane over the camera scroll with it in place of the x and z of the camera, which jump at a
	 * crossing.
	 */
	public static Vector2fc planeScroll() {
		return PLANE_SCROLL;
	}

	/**
	 * The up of the view in the face frame of the camera, as the edge camera turns it over an edge. The plane effects lie
	 * under it, so that they turn with the ground the view shows. The up of the time of day turns over a much wider band.
	 */
	public static Vector3fc viewUp() {
		return VIEW_UP;
	}

	/** True in every level of the cube, the Nether too, from the last frame. */
	public static boolean cubeLevel() {
		return cubeLevel;
	}

	/** Off the cube the plane is the flat ground, and the scroll is the x and z of the camera, as the pack has them. */
	public static void setFlatScroll(Vec3 camera) {
		cubeLevel = false;
		VIEW_UP.set(0.0F, 1.0F, 0.0F);
		if (innerView) {
			return;
		}
		PLANE_SCROLL.set((float) camera.x, (float) camera.z);
		// The next cube level starts from a jump, which does not count.
		LAST_CUBE_CAMERA.set(Float.MAX_VALUE);
	}

	/** While a view inside of another one is drawn, such as through a portal, the plane does not scroll. */
	public static void setInnerView(boolean inner) {
		innerView = inner;
	}

	/** Takes a position relative to the camera in the face frame of the camera to cube coordinates about the center. */
	public static Matrix4f cubeFromFeet() {
		return CUBE_FROM_FEET;
	}

	/** Half the size of the box whose rounded shells are the levels of equal height over the cube. */
	public static float core() {
		return core;
	}

	public static float centerY() {
		return centerY;
	}

	public static void setShaders(ShaderInstance air, ShaderInstance blit, ShaderInstance planet) {
		airShader = air;
		blitShader = blit;
		planetShader = planet;
	}

	/** Null takes the view away again. There is one at most. */
	public static void setSpaceView(@Nullable SpaceView view) {
		spaceView = view;
	}

	/** Off the cube there is no sky of the cube and no orbit. */
	public static void extractNone() {
		active = false;
		spaceShare = 0.0F;
		orbit = 0.0F;
		fogClear = 0.0F;
	}

	public static boolean active() {
		return active;
	}

	/** Brightness of the moon: full at night, faint on a day sky. */
	public static float moonBrightness() {
		return moonBrightness;
	}

	public static Vector3fc daySky() {
		return DAY_SKY;
	}

	/** 0 on the ground, 1 well above the air: how far the camera is into orbit. */
	public static float orbit() {
		return orbit;
	}

	public static float fogClear() {
		return fogClear;
	}

	/** The direction toward the sun in the cube frame. */
	public static Vector3fc sun() {
		return SUN;
	}

	public static float starMax() {
		return starMax;
	}

	private static void fillTable(ClientLevel level, CubeTime.State time, DynamicTexture texture, Vec3 sample, Vec3 planet) {
		float maxStars = 0.0F;
		float maxSky = 1.0E-4F;
		// The biomes do not change over the day, and a sample blends many of them.
		Vec3 fogBase = biomeFog(level, sample);
		Vec3 planetFogBase = orbit > 0.0F ? biomeFog(level, planet) : fogBase;
		for (int i = 0; i < TABLE_SIZE; i++) {
			// The middle of the texel, where the linear filter of the shaders gives it in full. From its start, a reading of
			// the table lagged vanilla by half a texel, which is not the same at the mirrored times of the dawn and the dusk.
			long sampleTicks = (2L * i + 1) * CubeTime.DAY_TICKS / (2 * TABLE_SIZE);
			Vector3f sky = time.sampleAt(sampleTicks, () -> level.getSkyColor(sample, 1.0F)).toVector3f();
			Vector3f fog = time.sampleAt(sampleTicks, () -> fogAt(level, fogBase));
			float stars = time.sampleAt(sampleTicks, () -> level.getStarBrightness(1.0F) * (1.0F - level.getRainLevel(1.0F)));
			float[] glow = time.sampleAt(sampleTicks, () -> level.effects().getSunriseColor(level.getTimeOfDay(1.0F), 1.0F));
			if (orbit > 0.0F) {
				// The colors of a biome belong to the ground under the camera. The planet seen from afar has one set, read
				// at the same place whatever the camera is over, or the whole sky changes where the camera crosses a biome.
				sky.lerp(time.sampleAt(sampleTicks, () -> level.getSkyColor(planet, 1.0F)).toVector3f(), orbit);
				fog.lerp(time.sampleAt(sampleTicks, () -> fogAt(level, planetFogBase)), orbit);
			}
			setPixel(texture, i, 0, stars, sky.x, sky.y, sky.z);
			setPixel(texture, i, 1, 1.0F, fog.x, fog.y, fog.z);
			if (glow == null) {
				setPixel(texture, i, 2, 0.0F, 0.0F, 0.0F, 0.0F);
			} else {
				setPixel(texture, i, 2, glow[3], glow[0], glow[1], glow[2]);
			}
			maxStars = Math.max(maxStars, stars);
			float brightest = Math.max(sky.x, Math.max(sky.y, sky.z));
			if (brightest > maxSky) {
				maxSky = brightest;
				DAY_SKY.set(sky);
			}
		}
		texture.upload();
		// Each upload of 1.21.1 turns the filter off again, and the sky then showed each color of the table as a band.
		texture.setFilter(true, false);
		starMax = Math.max(maxStars, 0.01F);
		daySkyMax = maxSky;
	}

	private static void setPixel(DynamicTexture texture, int x, int y, float a, float r, float g, float b) {
		// The pixels of 1.21.1 are ABGR.
		texture.getPixels().setPixelRGBA(x, y, FastColor.ABGR32.color(channel(a), channel(b), channel(g), channel(r)));
	}

	private static int channel(float value) {
		return Mth.clamp(Math.round(value * 255.0F), 0, 255);
	}

	private static Vec3 biomeFog(ClientLevel level, Vec3 pos) {
		return CubicSampler.gaussianSampleVec3(pos.subtract(2.0, 2.0, 2.0).scale(0.25),
			(x, y, z) -> Vec3.fromRGB24(level.getBiomeManager().getNoiseBiomeAtQuart(x, y, z).value().getFogColor()));
	}

	/** The fog color of vanilla at the time of day that the level holds, without the tint of the sunrise, as FogRenderer.setupColor makes it. */
	private static Vector3f fogAt(ClientLevel level, Vec3 base) {
		float day = Mth.clamp(Mth.cos(level.getTimeOfDay(1.0F) * Mth.TWO_PI) * 2.0F + 0.5F, 0.0F, 1.0F);
		Vector3f fog = level.effects().getBrightnessDependentFogColor(base, day).toVector3f();
		float rain = level.getRainLevel(1.0F);
		fog.mul(1.0F - rain * 0.5F, 1.0F - rain * 0.5F, 1.0F - rain * 0.4F);
		return fog.mul(1.0F - level.getThunderLevel(1.0F) * 0.5F);
	}

	/**
	 * Samples the colors of the day and the position of the camera and the sun for the next frame. The local time and
	 * the up come from the body center, the same point as the attribute probe of the camera (see CameraMixin).
	 */
	public static void extract(ClientLevel level, Vec3 camera, Vec3 body, double ticks) {
		SeamLayout layout = SeamLayout.of(level);
		CubeTime.State time = ((CubeTimeLevel) level).cubism$cubeTime();
		active = layout != null && time != null;
		if (!active) {
			return;
		}
		// A shader pack reads the texture of the planet on the ground too, for its auroras.
		PlanetView.prepare();
		Vec3 sample = layout.ownerStorage(camera);
		Vec3 planet = new Vec3(layout.offsetX(0) + 0.5, layout.centerY + layout.radius, 0.5);
		DynamicTexture texture = table;
		if (texture == null) {
			texture = new DynamicTexture(TABLE_SIZE, 3, false);
			table = texture;
		}
		if (level.getGameTime() != tableTick || orbit != tableOrbit || level != tableLevel) {
			tableTick = level.getGameTime();
			tableOrbit = orbit;
			tableLevel = level;
			fillTable(level, time, texture, sample, planet);
		}
		radius = layout.radius;
		// LevelExtractorMixin has set the surface up and the frame of the camera this frame.
		TILT.rotation(new Quaternionf().rotationTo(SURFACE_UP, new Vector3f(0.0F, 1.0F, 0.0F)));
		core = layout.radius - CubeTime.EDGE_BLEND;
		centerY = layout.centerY;

		// The fog of vanilla at the camera follows the local time there, which the shader needs to match the horizon.
		long cameraTicks = Math.floorMod((long) ticks + CubeTime.offsetTicks(layout, ticks, body.x, body.y, body.z), CubeTime.DAY_TICKS);
		double cubeX = FRAME.m30();
		double cubeY = FRAME.m31();
		double cubeZ = FRAME.m32();
		FRAME.m33(cameraTicks);
		// How high the camera is over the rounded cube, from cloud height to well past the top of the air.
		double over = Math.sqrt(sq(cubeX - Math.clamp(cubeX, -core, core)) + sq(cubeY - Math.clamp(cubeY, -core, core))
			+ sq(cubeZ - Math.clamp(cubeZ, -core, core))) - CubeTime.EDGE_BLEND - ORBIT_START;
		orbit = (float) Mth.smoothstep(Mth.clamp((float) (over / ORBIT_SPAN), 0.0F, 1.0F));
		spaceShare = spaceView == null ? 0.0F : Mth.clamp(spaceView.share(level, over + ORBIT_START), 0.0F, 1.0F);
		double aboveAir = over + ORBIT_START - (layout.stratosphereTop() - layout.radius);
		// Near an edge an entity moves to space by its side distance, before it is over the stratosphere.
		double ax = Math.abs(cubeX);
		double ay = Math.abs(cubeY);
		double az = Math.abs(cubeZ);
		double side = Math.max(Math.min(ax, ay), Math.min(Math.max(ax, ay), az));
		double toSide = side - layout.sideSpaceLevel() + 4.0 + FOG_CLEAR_SPAN;
		fogClear = (float) Mth.smoothstep(Mth.clamp((float) (Math.max(aboveAir, toSide) / FOG_CLEAR_SPAN), 0.0F, 1.0F));
		double[] sun = CubeTime.sunDirection(ticks);
		SUN.set(sun[0], sun[1], sun[2]);

		Vec3 cameraSky = level.getSkyColor(sample, 1.0F);
		float daylight = (float) Math.max(cameraSky.x, Math.max(cameraSky.y, cameraSky.z)) / daySkyMax;
		// From orbit the moon is lit by the sun whatever the local time under the camera is.
		moonBrightness = Mth.lerp(orbit, 1.0F - 0.85F * Mth.clamp(daylight, 0.0F, 1.0F), 1.0F) * (1.0F - spaceShare);
	}

	/**
	 * Draws the whole sky: space, the stars, the air over them, the sun and the moon, and the planet when the camera is
	 * in orbit. {@code turn} is the rotation of the view, and the stars are the buffer of vanilla.
	 */
	public static void render(
		ClientLevel level, Matrix4f turn, Matrix4f projection, float partialTicks, VertexBuffer stars, ResourceLocation sun, ResourceLocation moon
	) {
		Matrix3f sky = celestial;
		if (sky == null || airShader == null || blitShader == null || planetShader == null || table == null) {
			return;
		}
		// Read before the first draw: the fog of the sky pass, which the stars turn off.
		float skyEnd = Math.min(RenderSystem.getShaderFogEnd(), PLANET_SKY_END);
		boolean lowres = spaceShare < 1.0F && renderAirOffscreen(turn, projection, skyEnd);
		RenderSystem.depthMask(false);
		RenderSystem.disableDepthTest();
		RenderSystem.disableCull();
		RenderSystem.disableBlend();
		drawBlack(turn, projection);
		RenderSystem.enableBlend();

		Matrix4f celestialTurn = new Matrix4f(turn).mul(new Matrix4f(sky));
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		RenderSystem.setShaderColor(starMax, starMax, starMax, starMax);
		float fogStart = RenderSystem.getShaderFogStart();
		FogRenderer.setupNoFog();
		stars.bind();
		stars.drawWithShader(celestialTurn, projection, GameRenderer.getPositionShader());
		VertexBuffer.unbind();
		RenderSystem.setShaderFogStart(fogStart);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

		// Premultiplied alpha.
		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
		if (lowres) {
			blitAir();
		} else if (spaceShare < 1.0F) {
			drawAir(turn, projection, skyEnd);
		}

		RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
		drawSunAndMoon(level, celestialTurn, 1.0F - level.getRainLevel(partialTicks), sun, moon);
		if (spaceShare < 1.0F) {
			drawPlanet(turn, projection);
		}
		if (spaceShare > 0.0F) {
			drawSpaceView(level, turn, projection);
		}

		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.defaultBlendFunc();
		RenderSystem.disableBlend();
		RenderSystem.enableCull();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
	}

	private static void drawSunAndMoon(ClientLevel level, Matrix4f turn, float clear, ResourceLocation sun, ResourceLocation moon) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, clear);
		RenderSystem.setShaderTexture(0, sun);
		BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		quad.addVertex(turn, -30.0F, 100.0F, -30.0F).setUv(0.0F, 0.0F);
		quad.addVertex(turn, 30.0F, 100.0F, -30.0F).setUv(1.0F, 0.0F);
		quad.addVertex(turn, 30.0F, 100.0F, 30.0F).setUv(1.0F, 1.0F);
		quad.addVertex(turn, -30.0F, 100.0F, 30.0F).setUv(0.0F, 1.0F);
		BufferUploader.drawWithShader(quad.buildOrThrow());
		// Vanilla never shows the moon on a full day sky. On the cube it can stand high in the day, so it fades.
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, clear * moonBrightness);
		RenderSystem.setShaderTexture(0, moon);
		int phase = level.getMoonPhase();
		float u0 = phase % 4 / 4.0F;
		float v0 = phase / 4 % 2 / 2.0F;
		float u1 = u0 + 0.25F;
		float v1 = v0 + 0.5F;
		quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		quad.addVertex(turn, -20.0F, -100.0F, 20.0F).setUv(u1, v1);
		quad.addVertex(turn, 20.0F, -100.0F, 20.0F).setUv(u0, v1);
		quad.addVertex(turn, 20.0F, -100.0F, -20.0F).setUv(u0, v0);
		quad.addVertex(turn, -20.0F, -100.0F, -20.0F).setUv(u1, v0);
		BufferUploader.drawWithShader(quad.buildOrThrow());
	}

	/** The air at a part of the resolution, as its many steps per pixel cost much on a full screen. False where it can not be made. */
	private static boolean renderAirOffscreen(Matrix4f turn, Matrix4f projection, float skyEnd) {
		RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
		int scale = orbit > 0.1F ? 2 : 4;
		int w = Math.max(1, (main.width + scale - 1) / scale);
		int h = Math.max(1, (main.height + scale - 1) / scale);
		if (airTarget == null || airTarget.width != w || airTarget.height != h) {
			close();
			airTarget = new TextureTarget(w, h, false, Minecraft.ON_OSX);
			// Eight bits per channel show bands in the night sky.
			GlStateManager._bindTexture(airTarget.getColorTextureId());
			GlStateManager._texImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, w, h, 0, GL11.GL_RGBA, GL11.GL_FLOAT, null);
			airTarget.setFilterMode(GL11.GL_LINEAR);
			airTarget.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
		}
		airTarget.clear(Minecraft.ON_OSX);
		airTarget.bindWrite(true);
		RenderSystem.disableBlend();
		RenderSystem.disableCull();
		RenderSystem.disableDepthTest();
		drawAir(turn, projection, skyEnd);
		main.bindWrite(true);
		return true;
	}

	public static void close() {
		if (airTarget != null) {
			airTarget.destroyBuffers();
			airTarget = null;
		}
	}

	/** The view of another mod, in the axes of the cube. */
	private static void drawSpaceView(ClientLevel level, Matrix4f turn, Matrix4f projection) {
		Matrix4f view = new Matrix4f(turn).mul(new Matrix4f(FRAME.get3x3(new Matrix3f()).transpose()));
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		spaceView.draw(level, view, projection, new Vec3(FRAME.m30(), FRAME.m31(), FRAME.m32()), SUN, spaceShare);
	}

	private static void blitAir() {
		blitShader.setSampler("InSampler", airTarget.getColorTextureId());
		blitShader.safeGetUniform("Share").set(1.0F - spaceShare);
		RenderSystem.setShader(() -> blitShader);
		BufferBuilder quad = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
		quad.addVertex(-1.0F, -1.0F, 0.0F);
		quad.addVertex(1.0F, -1.0F, 0.0F);
		quad.addVertex(1.0F, 1.0F, 0.0F);
		quad.addVertex(-1.0F, 1.0F, 0.0F);
		BufferUploader.drawWithShader(quad.buildOrThrow());
	}

	private static void drawAir(Matrix4f turn, Matrix4f projection, float skyEnd) {
		if (box == null) {
			box = buildBox();
		}
		// Not through setSampler: the draw sets the numbered samplers from here.
		RenderSystem.setShaderTexture(0, table.getId());
		airShader.safeGetUniform("SkyEnd").set(skyEnd);
		setCubeUniforms(airShader);
		box.bind();
		box.drawWithShader(turn, projection, airShader);
		VertexBuffer.unbind();
	}

	private static void setCubeUniforms(ShaderInstance shader) {
		shader.safeGetUniform("CubeFrame").set(FRAME);
		shader.safeGetUniform("CubeInfo").set(radius, starMax, orbit, PLANET_SKY_END);
		shader.safeGetUniform("SunDirection").set(SUN);
	}

	/**
	 * Draws the planet over the sky of a shader pack, which has no program for it. The mesh leaves no depth, so the pack
	 * keeps it as the color of the sky.
	 */
	public static void renderPlanetWithPack(Matrix4f turn, Matrix4f projection) {
		if (planetShader != null) {
			RenderSystem.enableBlend();
			drawPlanet(turn, projection);
			RenderSystem.disableBlend();
		}
	}

	/**
	 * Draws the coarse planet over the stars, when the camera is in orbit. The sky draws first, so the planet can sort its
	 * own columns with the depth buffer, which is cleared again for the terrain.
	 */
	private static void drawPlanet(Matrix4f turn, Matrix4f projection) {
		VertexBuffer mesh = orbit > 0.0F ? PlanetView.mesh() : null;
		if (mesh == null) {
			return;
		}
		RenderSystem.defaultBlendFunc();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(true);
		RenderSystem.enableCull();
		setCubeUniforms(planetShader);
		mesh.bind();
		// The depth alone first: while the planet fades in, a column must not show through the one in front of it.
		RenderSystem.colorMask(false, false, false, false);
		drawPlanet(mesh, turn, projection);
		RenderSystem.colorMask(true, true, true, true);
		drawPlanet(mesh, turn, projection);
		VertexBuffer.unbind();
		emptyDepth(turn, projection);
	}

	/** Black over the whole view. A clear does not keep to the opening of a portal, and blacked out the world around it. */
	private static void drawBlack(Matrix4f turn, Matrix4f projection) {
		if (box == null) {
			box = buildBox();
		}
		float fogStart = RenderSystem.getShaderFogStart();
		FogRenderer.setupNoFog();
		RenderSystem.setShaderColor(0.0F, 0.0F, 0.0F, 1.0F);
		box.bind();
		box.drawWithShader(turn, projection, GameRenderer.getPositionShader());
		VertexBuffer.unbind();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.setShaderFogStart(fogStart);
	}

	/** Puts the depth of the whole view back to the farthest, drawn for the same reason as {@link #drawBlack}. */
	private static void emptyDepth(Matrix4f turn, Matrix4f projection) {
		if (SeamClient.IRIS && CubeShaderPatch.packInUse()) {
			RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
			return;
		}
		RenderSystem.disableCull();
		RenderSystem.colorMask(false, false, false, false);
		RenderSystem.depthFunc(GL11.GL_ALWAYS);
		GL11.glDepthRange(1.0, 1.0);
		drawBlack(turn, projection);
		GL11.glDepthRange(0.0, 1.0);
		RenderSystem.depthFunc(GL11.GL_LEQUAL);
		RenderSystem.colorMask(true, true, true, true);
	}

	private static void drawPlanet(VertexBuffer mesh, Matrix4f turn, Matrix4f projection) {
		if (SeamClient.IRIS && CubeShaderPatch.packInUse()) {
			IrisLink.drawIntoSky(mesh, turn, projection, planetShader);
		} else {
			mesh.drawWithShader(turn, projection, planetShader);
		}
	}

	/** A box around the camera. The shader turns each pixel of it into a view ray. */
	private static VertexBuffer buildBox() {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION);
		float s = 50.0F;
		for (int axis = 0; axis < 3; axis++) {
			for (int sign = -1; sign <= 1; sign += 2) {
				Vector3f[] corners = new Vector3f[4];
				for (int c = 0; c < 4; c++) {
					float[] p = new float[3];
					p[axis] = sign * s;
					p[(axis + 1) % 3] = c == 1 || c == 2 ? s : -s;
					p[(axis + 2) % 3] = c >= 2 ? s : -s;
					corners[c] = new Vector3f(p[0], p[1], p[2]);
				}
				for (int index : new int[] {0, 1, 2, 0, 2, 3}) {
					builder.addVertex(corners[index].x, corners[index].y, corners[index].z);
				}
			}
		}
		VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
		buffer.bind();
		buffer.upload(builder.buildOrThrow());
		VertexBuffer.unbind();
		return buffer;
	}
}

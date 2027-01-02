package dev.cubism.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.CubeShaderPatch;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import dev.cubism.time.CubeTimeLevel;
import java.lang.ref.WeakReference;
import java.nio.ByteBuffer;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

/**
 * A lightmap for each face of the cube, by the local time of the middle of the face: the terrain of a face that has
 * night is dark also while the camera stands in the day of the next one. All of them are in one texture, which takes
 * the place of the lightmap of vanilla. A vertex says in the free bits of its light which rows it reads, see
 * light.glsl, and the light of the camera is in the first rows, for everything that says nothing.
 */
public final class FaceLightmaps {
	private static final int FACES = SeamLayout.FACES.length;
	private static final int SIZE = 16;
	/** Over this many blocks before a diagonal the light of a face blends toward the one across it, as the local time does. */
	private static final double WIDTH = CubeTime.EDGE_BLEND;
	/** The weight of the face across an edge, from 0 to a half, in the 5 bits that light.glsl reads. */
	private static final int WEIGHT_STEPS = 31;
	/** Near an edge an entity this close to the camera takes the light of the camera, which is blended as the terrain is. */
	private static final double CAMERA_REACH = 48.0;
	/** The steps from the light of the camera's local time to full sunlight, for what is over the air. They lie after the faces. */
	private static final int SUN_STEPS = 16;
	private static final ResourceLocation LOCATION = ResourceLocation.fromNamespaceAndPath("cubism", "face_light_map");
	/**
	 * Reads the stacked lightmap in a terrain shader whose vertices have no free bits for the weights that light.glsl reads.
	 * {@code position} is the place of the vertex from the camera, {@code camera} the camera from the middle of the face in
	 * the frame of the face, with the width of the blend, and {@code face} the face or -1. The light of the face blends into
	 * that of the faces across its nearer edges, with a weight that grows toward the diagonal to each of them and is half at
	 * the diagonal, so both faces of an edge get the same light there.
	 */
	public static final String SHADER_FUNCTION = String.join("\n",
		"vec4 cubism_row(sampler2D lightmap, vec2 coord, int slot, int maps) {",
		"    return texture(lightmap, vec2(coord.x, (coord.y + float(slot)) / float(maps)));",
		"}",
		"",
		"vec4 cubism_light(sampler2D lightmap, vec2 coord, vec3 position, int face, vec4 camera) {",
		"    int maps = textureSize(lightmap, 0).y / 16;",
		"    if (maps <= 1) {",
		"        return texture(lightmap, coord);",
		"    }",
		"    coord = clamp(coord, vec2(0.5 / 16.0), vec2(15.5 / 16.0));",
		"    if (face < 0) {",
		"        return cubism_row(lightmap, coord, 0, maps);",
		"    }",
		"    vec3 local = camera.xyz + position;",
		"    vec2 weight = 0.5 * (1.0 - clamp((local.yy - abs(local.xz)) / camera.w, 0.0, 1.0));",
		"    int base = 1 + face * 5;",
		// The face keeps what the nearer edge leaves it.
		"    float own = 1.0 - max(weight.x, weight.y);",
		"    vec4 light = cubism_row(lightmap, coord, base, maps) * own",
		"        + cubism_row(lightmap, coord, base + (local.x >= 0.0 ? 1 : 2), maps) * weight.x",
		"        + cubism_row(lightmap, coord, base + (local.z >= 0.0 ? 3 : 4), maps) * weight.y;",
		"    return light / (own + weight.x + weight.y);",
		"}");
	private static @Nullable DynamicTexture stacked;
	/**
	 * The level that the lightmaps belong to. With Immersive Portals more than one level is drawn in a frame, each with its
	 * own lightmap. Those of the faces lit the blocks of a level without a cube after a view of the cube through a portal.
	 */
	private static WeakReference<ClientLevel> owner = new WeakReference<>(null);

	private FaceLightmaps() {}

	private static boolean ready() {
		ClientLevel level = Minecraft.getInstance().level;
		return level != null && owner.refersTo(level);
	}

	/**
	 * Draws the lightmaps of all faces and then the one of the camera. {@code draw} fills {@code pixels} at the time of
	 * day that the level holds. Returns false off the cube, where only the lightmap of vanilla is drawn.
	 */
	public static boolean update(@Nullable ClientLevel level, NativeImage pixels, Runnable draw) {
		SeamLayout layout = level == null ? null : SeamLayout.of(level);
		CubeTime.State time = level == null ? null : ((CubeTimeLevel) level).cubism$cubeTime();
		if (layout == null) {
			return false;
		}
		owner.clear();
		// The programs of a shader pack read a lightmap with one row.
		if (time == null || SeamClient.IRIS && CubeShaderPatch.packInUse()) {
			return false;
		}
		DynamicTexture texture = stacked;
		if (texture == null) {
			texture = new DynamicTexture(SIZE, SIZE * sunSlot(SUN_STEPS + 1), false);
			stacked = texture;
			Minecraft.getInstance().getTextureManager().register(LOCATION, texture);
		}
		NativeImage rows = texture.getPixels();
		long clock = CubeTime.clockTicks(level);
		for (int face = 0; face < FACES; face++) {
			// The middle of the top of the face: the surface there has the local time of the face.
			int offset = CubeTime.offsetTicks(layout, clock, layout.offsetX(face) + 0.5, layout.centerY + layout.radius, 0.5);
			time.sampleAt(clock + offset, () -> {
				time.withSunlight(0.0F, draw);
				return null;
			});
			copy(pixels, rows, slot(face, 0));
			for (int other = 0; other < FACES; other++) {
				for (int side = 0; side < 4; side++) {
					if (neighbor(layout, other, side) == face) {
						copy(pixels, rows, slot(other, side + 1));
					}
				}
			}
		}
		time.withSunlight(0.0F, draw);
		copy(pixels, rows, sunSlot(0));
		time.withSunlight(1.0F, draw);
		copy(pixels, rows, sunSlot(SUN_STEPS));
		for (int step = 1; step < SUN_STEPS; step++) {
			mix(rows, sunSlot(0), sunSlot(SUN_STEPS), (float) step / SUN_STEPS, sunSlot(step));
		}
		draw.run();
		copy(pixels, rows, 0);
		texture.upload();
		owner = new WeakReference<>(level);
		return true;
	}

	private static void copy(NativeImage from, NativeImage to, int slot) {
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				to.setPixelRGBA(x, slot * SIZE + y, from.getPixelRGBA(x, y));
			}
		}
	}

	private static void mix(NativeImage rows, int from, int to, float share, int slot) {
		for (int y = 0; y < SIZE; y++) {
			for (int x = 0; x < SIZE; x++) {
				rows.setPixelRGBA(x, slot * SIZE + y,
					FastColor.ARGB32.lerp(share, rows.getPixelRGBA(x, from * SIZE + y), rows.getPixelRGBA(x, to * SIZE + y)));
			}
		}
	}

	/** Binds the lightmaps of the faces in place of the one of vanilla. */
	public static void bind() {
		if (!ready()) {
			return;
		}
		RenderSystem.setShaderTexture(2, LOCATION);
		bindTexture();
	}

	/** Binds the lightmaps of the faces to the active texture unit, or nothing off the cube. */
	public static void bindTexture() {
		if (!ready()) {
			return;
		}
		Minecraft.getInstance().getTextureManager().bindForSetup(LOCATION);
		RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
		RenderSystem.texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
	}

	/**
	 * The light of an entity, a block entity or a particle at a position. Their shaders read one texel of the lightmap,
	 * so the row of the face goes over the sky light, without a blend.
	 */
	public static int tag(int light, double x, double y, double z) {
		SeamLayout layout = SeamClient.layout;
		int bx = Mth.floor(x), bz = Mth.floor(z);
		// A light that is tagged already keeps its row.
		if (layout == null || (light & 0xFF00FF00) != 0 || !ready()) {
			return light;
		}
		// A ship of Sable is stored far from the cube, so only what is in one of its regions has a height over it.
		if (layout.regionAt(bx, bz) != -1) {
			int step = Math.round(CubeTime.sunlight(layout, x, y, z) * SUN_STEPS);
			if (step > 0) {
				return light | sunSlot(step) << 24;
			}
		}
		if (!layout.inRegion(bx, bz)) {
			return light;
		}
		int face = layout.faceIndexAt(bx);
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		double depth = y - layout.centerY - Math.max(Math.abs(x - layout.offsetX(face)), Math.abs(z));
		if (depth < WIDTH && dev.cubism.seam.SeamInteraction.intoRegionOf(layout, camera, x, z).distanceToSqr(x, y, z) < CAMERA_REACH * CAMERA_REACH) {
			return light;
		}
		return light | slot(face, 0) << 24;
	}

	public static int tag(int light, BlockPos pos) {
		return tag(light, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
	}

	/**
	 * Tags the light of each vertex of a section of the terrain with its face, whether the nearer edge in x and in z is the
	 * one at -x or -z, and the weights of the faces across those two edges. The mesh keeps it from frame to frame, and a
	 * lightmap with one row reads only the light bits.
	 */
	public static void tagTerrain(@Nullable SeamLayout layout, MeshData mesh, BlockPos origin) {
		if (layout == null || !layout.inRegion(origin.getX(), origin.getZ())) {
			return;
		}
		int stride = mesh.drawState().format().getVertexSize();
		int light = mesh.drawState().format().getOffset(VertexFormatElement.UV2);
		int face = layout.faceIndexAt(origin.getX());
		ByteBuffer vertices = mesh.vertexBuffer();
		int start = vertices.position();
		for (int i = 0; i < mesh.drawState().vertexCount(); i++) {
			int vertex = start + i * stride;
			double x = origin.getX() + vertices.getFloat(vertex) - layout.offsetX(face);
			double y = origin.getY() + vertices.getFloat(vertex + 4) - layout.centerY;
			double z = origin.getZ() + vertices.getFloat(vertex + 8);
			int xSide = x >= 0 ? 0 : 1, zSide = z >= 0 ? 0 : 1;
			int wx = weight(layout, face, xSide, y - Math.abs(x)), wz = weight(layout, face, 2 + zSide, y - Math.abs(z));
			int block = vertices.getShort(vertex + light) & 0xFF, sky = vertices.getShort(vertex + light + 2) & 0xFF;
			vertices.putShort(vertex + light, (short) (block | wx << 8 | (wz & 7) << 13));
			vertices.putShort(vertex + light + 2, (short) (sky | face + 1 << 8 | xSide << 11 | zSide << 12 | (wz >> 3) << 13 | 0x8000));
		}
	}

	/** The weight of the face across a side at {@code height} over the diagonal: {@link #WEIGHT_STEPS} for a half. */
	private static int weight(SeamLayout layout, int face, int side, double height) {
		if (height >= WIDTH || neighbor(layout, face, side) < 0) {
			return 0;
		}
		return (int) Math.round((1.0 - Mth.clamp(height / WIDTH, 0.0, 1.0)) * WEIGHT_STEPS);
	}

	/** Slot 0 is the lightmap of the camera; then for each face its own and the ones across +X, -X, +Z and -Z. */
	private static int slot(int face, int part) {
		return 1 + face * 5 + part;
	}

	private static int sunSlot(int step) {
		return slot(FACES, 0) + step;
	}

	/** The face across the +X, -X, +Z or -Z edge of a face in its storage frame, or -1. */
	private static int neighbor(SeamLayout layout, int face, int side) {
		int[] m = layout.rotation(face);
		int sign = side % 2 == 0 ? 1 : -1, column = side < 2 ? 0 : 2;
		for (int other = 0; other < FACES; other++) {
			int[] n = layout.rotation(other);
			if (n[1] == sign * m[column] && n[4] == sign * m[3 + column] && n[7] == sign * m[6 + column]) {
				return other;
			}
		}
		return -1;
	}
}

package dev.cubism.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.CubeShaderPatch;
import dev.cubism.client.compat.iris.IrisFaceUniforms;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.time.CubeTime;
import java.util.Arrays;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Vanilla cloud layers, one per face, that fold over the edges of the cube. Each layer stops at the wedge of its face.
 * The camera face and its four neighbors draw, each turned into the frame of the camera face like the chunks of the
 * seam.
 *
 * <p>As in vanilla, one pattern of cells pans across the sky and never changes shape. It runs like a belt around the X
 * axis of the cube: cut the cloud shell with a plane of constant X, and on the faces UP, SOUTH, DOWN and NORTH the cut
 * is a square loop that the clouds slide along. The pattern is the belt unrolled: its rows go along X, and its columns
 * go along the loop, which wraps. The belt lines up across its four edges. EAST continues the pattern of UP over their
 * edge, and WEST continues DOWN, so the two move in opposite directions. Each lines up with the belt on that one edge
 * only. On every face the cell grid slides with the pattern, as vanilla slides its grid.
 *
 * <p>All state is used on the render thread only.
 */
public final class CubeClouds {
	private static final int CELL = 12;
	/** Cells per side of the texture of a layer. A face at the cloud height is about 54 cells wide. */
	private static final int SIZE = 64;
	/** Vanilla clouds move this many blocks per tick. */
	private static final double SPEED = 0.03;
	/** The part of the pattern that is cloud, as in the vanilla cloud texture. */
	private static final double COVERAGE = 0.27;
	private static final long PATTERN_SEED = 0x636C6F7564L;
	/**
	 * The faces turn into each other about the center of the local block (0, 0, 0), not about its corner, as the seam
	 * motion does. Cube positions here are measured from that center.
	 */
	private static final double CENTER = 0.5;
	/** The thickness of the clouds. */
	private static final float HEIGHT = 4.0F;
	private static final float ALPHA = 0.8F;
	private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

	/** The clouds of each face, as a mesh from the first cell of its grid. */
	private static final @Nullable VertexBuffer[] LAYERS = new VertexBuffer[SeamLayout.FACES.length];
	/** What the mesh of each layer shows, to rebuild it only when that changes. */
	private static final long[] MESH_KEYS = new long[SeamLayout.FACES.length];
	private static @Nullable CloudStatus builtStatus;
	private static boolean builtForPack;
	private static @Nullable ShaderInstance shader;

	/** The cloud cells of the unrolled belt: rows along X from {@link #firstRow}, columns along the loop. */
	private static boolean @Nullable [][] pattern;
	private static int firstRow;

	static {
		Arrays.fill(MESH_KEYS, Long.MIN_VALUE);
	}

	private CubeClouds() {}

	public static void setShader(ShaderInstance loaded) {
		shader = loaded;
	}

	/** Draws the layers of all faces. Returns false outside the cube, where the vanilla layer draws. */
	public static boolean render(
		@Nullable SeamLayout layout, Matrix4f turn, Matrix4f projection, Vec3 color, CloudStatus status, float bottomY, Vec3 cameraPos, float cloudsEnd,
		long gameTime, float partialTicks
	) {
		ShaderInstance clouds = shader;
		if (layout == null || clouds == null) {
			return false;
		}
		// The loop at the cloud height must be a whole number of cells long, so that the pattern wraps on itself.
		// That needs a height in steps of 1.5 blocks over the center.
		double height = Math.round((bottomY - layout.centerY - CENTER) / 1.5) * 1.5;
		int loopCells = (int) Math.round(8.0 * height / CELL);
		// EAST and WEST continue the rows past the belt, as far as three times the height.
		int rows = 2 * Mth.ceil(3.0 * height / CELL) + 2;
		boolean[][] cells = pattern;
		if (cells == null || cells.length != rows || cells[0].length != loopCells) {
			cells = buildPattern(rows, loopCells);
			pattern = cells;
			firstRow = -rows / 2;
			Arrays.fill(MESH_KEYS, Long.MIN_VALUE);
		}
		boolean pack = SeamClient.IRIS && CubeShaderPatch.packInUse();
		if (status != builtStatus || pack != builtForPack) {
			builtStatus = status;
			builtForPack = pack;
			Arrays.fill(MESH_KEYS, Long.MIN_VALUE);
		}
		int cameraFace = layout.regionOfX(Mth.floor(cameraPos.x));
		long loopTicks = Math.round(8.0 * height / SPEED);
		double drift = (Math.floorMod(gameTime, loopTicks) + partialTicks) * SPEED;
		// A face spans twice the height, and the grid slides by up to a cell.
		int size = Mth.ceil(2.0 * height / CELL) + 3;

		clouds.safeGetUniform("CloudInfo").set(CubeSky.orbit(), (float) (layout.radius - CubeTime.EDGE_BLEND));
		clouds.safeGetUniform("CloudColor").set((float) color.x, (float) color.y, (float) color.z, 1.0F);
		clouds.safeGetUniform("CloudsEnd").set(cloudsEnd);
		double[][] offsets = new double[LAYERS.length][];
		for (int face = 0; face < LAYERS.length; face++) {
			int[] m = layout.rotation(face);
			// Each local axis runs along one pattern axis. The grid shifts so that its cell borders fall on the cell
			// borders of the pattern, which slide with the drift along the loop.
			double[] origin = patternAt(m, height, 0.0, 0.0);
			double shiftX = gridShift(origin, patternAt(m, height, 1.0, 0.0), drift);
			double shiftZ = gridShift(origin, patternAt(m, height, 0.0, 1.0), drift);
			int firstX = Mth.floor((-height - CELL - shiftX) / CELL);
			int firstZ = Mth.floor((-height - CELL - shiftZ) / CELL);
			long key = ((long) firstX << 32) ^ (firstZ & 0xFFFFFFFFL);
			if (MESH_KEYS[face] != key || LAYERS[face] == null) {
				MESH_KEYS[face] = key;
				buildMesh(face, cloudsOf(m, height, drift, shiftX, shiftZ, firstX, firstZ, size, cells), size, status);
			}
			offsets[face] = new double[] {firstX * (double) CELL + shiftX - CENTER, height, firstZ * (double) CELL + shiftZ - CENTER};
		}

		// As in vanilla, the depth of fancy clouds goes first, so that no cloud shows through a nearer one.
		for (int pass = status == CloudStatus.FANCY ? 0 : 1; pass < 2; pass++) {
			RenderType type = pass == 0 ? RenderType.cloudsDepthOnly() : RenderType.clouds();
			type.setupRenderState();
			if (pass == 1 && status == CloudStatus.FANCY) {
				// Some graphics drivers round the depth of the two passes differently, and the sky showed through in dots
				// where the color came out behind its own depth. Less than the thickness of a cloud, so no far side shows.
				RenderSystem.polygonOffset(0.0F, -3.0F);
				RenderSystem.enablePolygonOffset();
			}
			if (pack) {
				// The program of the pack takes the color from here, and the texture tells it where a cloud is.
				RenderSystem.setShaderColor((float) color.x, (float) color.y, (float) color.z, 1.0F);
				RenderSystem.setShaderTexture(0, WHITE);
			}
			for (int face = 0; face < LAYERS.length; face++) {
				if (pack) {
					drawLayerWithPack(layout, face, cameraFace, offsets[face], turn, projection, cameraPos);
				} else {
					drawLayer(layout, face, cameraFace, offsets[face], turn, projection, cameraPos, clouds);
				}
			}
			if (pack) {
				RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
				IrisFaceUniforms.endFaces();
			}
			VertexBuffer.unbind();
			RenderSystem.polygonOffset(0.0F, 0.0F);
			RenderSystem.disablePolygonOffset();
			type.clearRenderState();
		}
		return true;
	}

	private static void drawLayer(
		SeamLayout layout, int face, int cameraFace, double[] offset, Matrix4f turn, Matrix4f projection, Vec3 cameraPos, ShaderInstance clouds
	) {
		VertexBuffer layer = LAYERS[face];
		if (layer == null || layer.isInvalid()) {
			return;
		}
		Matrix4f rotation = rotation(layout.motion(face, cameraFace));
		int[] m = layout.rotation(face);
		Matrix4f toCube = new Matrix4f();
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 3; column++) {
				toCube.setRowColumn(row, column, m[row * 3 + column]);
			}
		}
		toCube.setColumn(3, new Vector4f(CubeSky.sun(), 1.0F));
		Vec3 camera = SeamInteraction.move(layout.motion(cameraFace, face), cameraPos);
		clouds.safeGetUniform("CubeFrame").set(toCube);
		clouds.safeGetUniform("CameraInFace").set((float) (camera.x - layout.offsetX(face) - CENTER), (float) (camera.y - layout.centerY - CENTER), (float) (camera.z - CENTER));
		clouds.safeGetUniform("LayerOffset").set((float) offset[0], (float) offset[1], (float) offset[2]);
		layer.bind();
		layer.drawWithShader(new Matrix4f(turn).mul(rotation), projection, clouds);
	}

	private static Matrix4f rotation(int[] m) {
		return new Matrix4f(m[0], m[3], m[6], 0, m[1], m[4], m[7], 0, m[2], m[5], m[8], 0, 0, 0, 0, 1);
	}

	/**
	 * Iris lets the shader of these clouds write nothing, so a pack that asks for the clouds of vanilla draws them with its
	 * own program. It does not cut a layer at the wedge of its face, and the layers overlap by a cell or two at the edges.
	 */
	private static void drawLayerWithPack(SeamLayout layout, int face, int cameraFace, double[] offset, Matrix4f turn, Matrix4f projection, Vec3 cameraPos) {
		VertexBuffer layer = LAYERS[face];
		ShaderInstance program = RenderSystem.getShader();
		if (layer == null || layer.isInvalid() || program == null) {
			return;
		}
		int[] toCamera = layout.motion(face, cameraFace);
		Vec3 camera = SeamInteraction.move(layout.motion(cameraFace, face), cameraPos);
		IrisFaceUniforms.beginFace(toCamera);
		layer.bind();
		layer.drawWithShader(new Matrix4f(turn).mul(rotation(toCamera)).translate(
			(float) (offset[0] - (camera.x - layout.offsetX(face) - CENTER)), (float) (offset[1] - (camera.y - layout.centerY - CENTER)),
			(float) (offset[2] - (camera.z - CENTER))), projection, program);
	}

	/**
	 * The pattern position of a point of the cloud layer of a face, from its local X and Z: the row coordinate, then
	 * the distance along the loop. On the belt the row coordinate is cube X, and the loop distance is zero at the center
	 * of UP and grows by twice the height per face, in the direction of X cross the face normal. A cap continues the
	 * rows of its belt face past their shared edge, with the same loop distance.
	 */
	private static double[] patternAt(int[] m, double height, double localX, double localZ) {
		double x = localX - CENTER;
		double z = localZ - CENTER;
		double cubeX = m[0] * x + m[1] * height + m[2] * z;
		double cubeY = m[3] * x + m[4] * height + m[5] * z;
		double cubeZ = m[6] * x + m[7] * height + m[8] * z;
		if (m[1] == 1) {
			return new double[] {2.0 * height - cubeY, cubeZ};
		}
		if (m[1] == -1) {
			return new double[] {-2.0 * height - cubeY, 4.0 * height - cubeZ};
		}
		double loopCenter = m[4] == 1 ? 0.0 : m[7] == 1 ? 2.0 * height : m[4] == -1 ? 4.0 * height : 6.0 * height;
		return new double[] {cubeX, loopCenter - m[7] * cubeY + m[4] * cubeZ};
	}

	/** The shift of the grid along one local axis, which runs along either the rows or the loop of the pattern. */
	private static double gridShift(double[] origin, double[] step, double drift) {
		double loop = step[1] - origin[1];
		return loop != 0.0 ? loop * (drift - origin[1]) : -(step[0] - origin[0]) * origin[0];
	}

	/**
	 * Cell (a, b) of a face spans local X from 12a + shiftX and local Z from 12b + shiftZ. The shifts put the cell
	 * borders on the pattern borders, so the pattern cell of each grid cell stays the same as the grid slides.
	 */
	private static boolean[][] cloudsOf(
		int[] m, double height, double drift, double shiftX, double shiftZ, int firstX, int firstZ, int size, boolean[][] cells
	) {
		// One more cell on each side, for the walls at the rim.
		boolean[][] cloud = new boolean[size + 2][size + 2];
		for (int b = -1; b <= size; b++) {
			for (int a = -1; a <= size; a++) {
				double[] center = patternAt(m, height, (firstX + a) * CELL + CELL / 2.0 + shiftX, (firstZ + b) * CELL + CELL / 2.0 + shiftZ);
				cloud[b + 1][a + 1] = cell(cells, Mth.floor(center[0] / CELL), Mth.floor((center[1] - drift) / CELL));
			}
		}
		return cloud;
	}

	private static boolean cell(boolean[][] cells, int row, int column) {
		int i = row - firstRow;
		return i >= 0 && i < cells.length && cells[i][Math.floorMod(column, cells[i].length)];
	}

	private static void buildMesh(int face, boolean[][] cloud, int size, CloudStatus status) {
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS,
			builtForPack ? DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL : DefaultVertexFormat.POSITION_COLOR);
		boolean fancy = status == CloudStatus.FANCY;
		for (int b = 0; b < size; b++) {
			for (int a = 0; a < size; a++) {
				if (!cloud[b + 1][a + 1]) {
					continue;
				}
				float x0 = a * CELL, x1 = x0 + CELL, z0 = b * CELL, z1 = z0 + CELL;
				// The shades of vanilla for each side.
				quad(builder, fancy ? 0.7F : 1.0F, 0, -1, 0, x0, 0, z1, x1, 0, z1, x1, 0, z0, x0, 0, z0);
				if (!fancy) {
					continue;
				}
				quad(builder, 1.0F, 0, 1, 0, x0, HEIGHT, z1, x1, HEIGHT, z1, x1, HEIGHT, z0, x0, HEIGHT, z0);
				if (!cloud[b + 1][a]) {
					quad(builder, 0.9F, -1, 0, 0, x0, 0, z1, x0, HEIGHT, z1, x0, HEIGHT, z0, x0, 0, z0);
				}
				if (!cloud[b + 1][a + 2]) {
					quad(builder, 0.9F, 1, 0, 0, x1, 0, z1, x1, HEIGHT, z1, x1, HEIGHT, z0, x1, 0, z0);
				}
				if (!cloud[b][a + 1]) {
					quad(builder, 0.8F, 0, 0, -1, x0, HEIGHT, z0, x1, HEIGHT, z0, x1, 0, z0, x0, 0, z0);
				}
				if (!cloud[b + 2][a + 1]) {
					quad(builder, 0.8F, 0, 0, 1, x0, HEIGHT, z1, x1, HEIGHT, z1, x1, 0, z1, x0, 0, z1);
				}
			}
		}
		if (LAYERS[face] != null) {
			LAYERS[face].close();
			LAYERS[face] = null;
		}
		var mesh = builder.build();
		if (mesh != null) {
			VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
			buffer.bind();
			buffer.upload(mesh);
			VertexBuffer.unbind();
			LAYERS[face] = buffer;
		}
	}

	private static void quad(BufferBuilder builder, float shade, float normalX, float normalY, float normalZ, float... p) {
		for (int i = 0; i < 12; i += 3) {
			builder.addVertex(p[i], p[i + 1], p[i + 2]);
			if (builtForPack) {
				builder.setUv(0.5F, 0.5F).setNormal(normalX, normalY, normalZ);
			}
			builder.setColor(shade, shade, shade, ALPHA);
		}
	}

	/**
	 * Clumps of short bars, longer along the loop than across it, like the clouds of the vanilla texture, which are
	 * longer along their motion.
	 */
	private static boolean[][] buildPattern(int rows, int columns) {
		RandomSource random = RandomSource.create(PATTERN_SEED);
		boolean[][] cells = new boolean[rows][columns];
		int filled = 0;
		int target = (int) (COVERAGE * rows * columns);
		while (filled < target) {
			int centerRow = random.nextInt(rows);
			int centerColumn = random.nextInt(columns);
			double spreadRow = 0.7 + random.nextDouble() * 1.5;
			double spreadColumn = spreadRow * (1.8 + random.nextDouble() * 0.8);
			int bars = 4 + random.nextInt(13);
			for (int bar = 0; bar < bars; bar++) {
				int row0 = (int) Math.round(centerRow + random.nextGaussian() * spreadRow);
				int column0 = (int) Math.round(centerColumn + random.nextGaussian() * spreadColumn);
				int thickness = 2 + random.nextInt(2);
				int length = 3 + random.nextInt(5);
				for (int row = row0; row < row0 + thickness; row++) {
					if (row < 0 || row >= rows) {
						continue;
					}
					for (int column = column0 - length / 2; column < column0 - length / 2 + length; column++) {
						int wrapped = Math.floorMod(column, columns);
						if (!cells[row][wrapped]) {
							cells[row][wrapped] = true;
							filled++;
						}
					}
				}
			}
		}
		return cells;
	}

	public static void close() {
		for (int face = 0; face < LAYERS.length; face++) {
			if (LAYERS[face] != null) {
				LAYERS[face].close();
				LAYERS[face] = null;
			}
		}
		Arrays.fill(MESH_KEYS, Long.MIN_VALUE);
	}
}

package dev.cubism.client.render;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.client.SeamClient;
import dev.cubism.worldgen.PlanetMap;
import dev.cubism.cube.SeamLayout;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.slf4j.LoggerFactory;

/**
 * The cube from space as a coarse mesh, for where the levels of detail draw nothing and for a game without them. The
 * heights and colors come from the server ({@link PlanetMap}). The columns stand on the flat faces where the blocks
 * stand, and the faces meet at the diagonals as the blocks do.
 */
public final class PlanetView {
	/** Blocks that each column top sits under the lowest of its nodes. */
	private static final int SINK = 6;

	private static byte @Nullable [] data;
	private static @Nullable VertexBuffer mesh;
	private static @Nullable SeamLayout builtFor;

	private PlanetView() {}

	public static void load(byte[] bytes) {
		close();
		data = bytes;
	}

	public static void close() {
		if (mesh != null) {
			if (!mesh.isInvalid()) {
				mesh.close();
			}
			mesh = null;
		}
		builtFor = null;
	}

	public static void clear() {
		close();
		data = null;
	}

	/** The mesh buffer, built when the data or the layout is new. Null while the server has not sent the map. */
	static @Nullable VertexBuffer mesh() {
		prepare();
		return mesh != null && !mesh.isInvalid() ? mesh : null;
	}

	/** Builds the mesh and the texture when the data or the layout is new. */
	static void prepare() {
		SeamLayout layout = SeamClient.layout;
		if (data == null || layout == null || (mesh != null && !mesh.isInvalid() && builtFor == layout)) {
			return;
		}
		close();
		build(layout, data);
		builtFor = layout;
	}

	/**
	 * Cells are columns: a flat top at one height, and a wall on each side where the next cell is lower. The terrain of a
	 * face goes on past its edge up to the diagonal, so the columns are cut by the four diagonal planes of the face, as
	 * the blocks of the world are, and each face shows the cut where it stands higher than the next face.
	 */
	private static void build(SeamLayout layout, byte[] bytes) {
		double[] bounds = PlanetMap.bounds(layout);
		int cells = bounds.length - 1;
		int faces = SeamLayout.FACES.length;
		if (bytes.length != faces * cells * cells * PlanetMap.BYTES_PER_CELL) {
			LoggerFactory.getLogger("cubism").warn("Planet map has {} bytes, expected {}", bytes.length, faces * cells * cells * PlanetMap.BYTES_PER_CELL);
			// A map of another version of the mod. Without it, this ran again each frame.
			data = null;
			return;
		}
		ByteBuffer in = ByteBuffer.wrap(bytes);
		int[][] height = new int[faces][cells * cells];
		int[][] color = new int[faces][cells * cells];
		for (int face = 0; face < faces; face++) {
			for (int n = 0; n < cells * cells; n++) {
				height[face][n] = in.getShort();
				color[face][n] = 0xFF000000 | (in.get() & 0xFF) << 16 | (in.get() & 0xFF) << 8 | (in.get() & 0xFF);
				in.get();
			}
		}
		int radius = layout.radius;
		int[][] top = new int[faces][cells * cells];
		int lowest = Integer.MAX_VALUE;
		for (int face = 0; face < faces; face++) {
			for (int i = 0; i < cells; i++) {
				for (int j = 0; j < cells; j++) {
					// Under the real ground, so that where the terrain draws it covers the mesh, and the mesh shows only
					// where no terrain draws: the lowest of the cell and of the cells beside it that stand on this face.
					int low = height[face][i * cells + j];
					for (int d = 0; d < 4; d++) {
						int ni = i + (d == 0 ? 1 : d == 1 ? -1 : 0);
						int nj = j + (d == 2 ? 1 : d == 3 ? -1 : 0);
						if (ni >= 0 && ni < cells && nj >= 0 && nj < cells && onFace(bounds, ni, nj, height[face][ni * cells + nj], radius)) {
							low = Math.min(low, height[face][ni * cells + nj]);
						}
					}
					top[face][i * cells + j] = low - SINK;
					if (onFace(bounds, i, j, height[face][i * cells + j], radius)) {
						lowest = Math.min(lowest, low - SINK);
					}
				}
			}
		}
		// The cuts reach down to the lowest column. Deeper, the planet is solid and no cut shows.
		double bottom = radius + lowest - 1;
		try (ByteBufferBuilder buffer = new ByteBufferBuilder(1 << 20)) {
			BufferBuilder builder = new BufferBuilder(buffer, VertexFormat.Mode.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
			int total = 0;
			for (int face = 0; face < faces; face++) {
				int[] m = layout.rotation(face);
				for (int i = 0; i < cells; i++) {
					for (int j = 0; j < cells; j++) {
						double y = radius + top[face][i * cells + j];
						int c = color[face][i * cells + j];
						double u0 = bounds[i], u1 = bounds[i + 1], v0 = bounds[j], v1 = bounds[j + 1];
						double lo = Math.max(u0, bottom), hi = Math.min(u1, y);
						if (lo < hi) {
							total += polygon(builder, m, c, 1, -1, 0, new double[] {lo, lo, v0}, new double[] {hi, hi, v0}, new double[] {hi, hi, v1}, new double[] {lo, lo, v1});
						}
						lo = Math.max(-u1, bottom);
						hi = Math.min(-u0, y);
						if (lo < hi) {
							total += polygon(builder, m, c, -1, -1, 0, new double[] {-lo, lo, v0}, new double[] {-hi, hi, v0}, new double[] {-hi, hi, v1}, new double[] {-lo, lo, v1});
						}
						lo = Math.max(v0, bottom);
						hi = Math.min(v1, y);
						if (lo < hi) {
							total += polygon(builder, m, c, 0, -1, 1, new double[] {u0, lo, lo}, new double[] {u1, lo, lo}, new double[] {u1, hi, hi}, new double[] {u0, hi, hi});
						}
						lo = Math.max(-v1, bottom);
						hi = Math.min(-v0, y);
						if (lo < hi) {
							total += polygon(builder, m, c, 0, -1, -1, new double[] {u0, lo, -lo}, new double[] {u1, lo, -lo}, new double[] {u1, hi, -hi}, new double[] {u0, hi, -hi});
						}
					}
				}
				for (int i = 0; i < cells; i++) {
					for (int j = 0; j < cells; j++) {
						int t = top[face][i * cells + j];
						double y = radius + t;
						int c = color[face][i * cells + j];
						double u0 = bounds[i], u1 = bounds[i + 1], v0 = bounds[j], v1 = bounds[j + 1];
						total += polygon(builder, m, c, 0, 1, 0, new double[] {u0, y, v0}, new double[] {u0, y, v1}, new double[] {u1, y, v1}, new double[] {u1, y, v0});
						if (i + 1 < cells && top[face][(i + 1) * cells + j] < t) {
							double low = radius + top[face][(i + 1) * cells + j];
							total += polygon(builder, m, c, 1, 0, 0, new double[] {u1, low, v0}, new double[] {u1, y, v0}, new double[] {u1, y, v1}, new double[] {u1, low, v1});
						}
						if (i > 0 && top[face][(i - 1) * cells + j] < t) {
							double low = radius + top[face][(i - 1) * cells + j];
							total += polygon(builder, m, c, -1, 0, 0, new double[] {u0, low, v0}, new double[] {u0, y, v0}, new double[] {u0, y, v1}, new double[] {u0, low, v1});
						}
						if (j + 1 < cells && top[face][i * cells + j + 1] < t) {
							double low = radius + top[face][i * cells + j + 1];
							total += polygon(builder, m, c, 0, 0, 1, new double[] {u0, low, v1}, new double[] {u0, y, v1}, new double[] {u1, y, v1}, new double[] {u1, low, v1});
						}
						if (j > 0 && top[face][i * cells + j - 1] < t) {
							double low = radius + top[face][i * cells + j - 1];
							total += polygon(builder, m, c, 0, 0, -1, new double[] {u0, low, v0}, new double[] {u0, y, v0}, new double[] {u1, y, v0}, new double[] {u1, low, v0});
						}
					}
				}
			}
			VertexBuffer built = new VertexBuffer(VertexBuffer.Usage.STATIC);
			built.bind();
			built.upload(builder.buildOrThrow());
			VertexBuffer.unbind();
			mesh = built;
		}
	}

	/** Whether the column of a cell stands on its face: its top is inside the diagonals of the face. */
	private static boolean onFace(double[] bounds, int i, int j, int height, int radius) {
		double u = (bounds[i] + bounds[i + 1]) / 2.0;
		double v = (bounds[j] + bounds[j + 1]) / 2.0;
		return Math.max(Math.abs(u), Math.abs(v)) <= radius + height;
	}

	/**
	 * A polygon in the frame of a face (u, height from the cube center, v), cut to the part on the face, where
	 * {@code |u|} and {@code |v|} are at most the height, as the diagonals cut the blocks. It is wound to face
	 * {@code (nu, ny, nv)}, the outside, so that culling keeps it toward the camera.
	 */
	private static int polygon(BufferBuilder builder, int[] m, int color, double nu, double ny, double nv, double[]... corners) {
		List<double[]> points = new ArrayList<>(List.of(corners));
		for (int plane = 0; plane < 4 && points.size() >= 3; plane++) {
			points = clip(points, plane < 2 ? 0 : 2, plane % 2 == 0 ? 1.0 : -1.0);
		}
		if (points.size() < 3) {
			return 0;
		}
		double su = 0.0, sy = 0.0, sv = 0.0;
		for (int k = 0; k < points.size(); k++) {
			double[] a = points.get(k);
			double[] b = points.get((k + 1) % points.size());
			su += (a[1] - b[1]) * (a[2] + b[2]);
			sy += (a[2] - b[2]) * (a[0] + b[0]);
			sv += (a[0] - b[0]) * (a[1] + b[1]);
		}
		if (su * nu + sy * ny + sv * nv < 0.0) {
			Collections.reverse(points);
		}
		int count = 0;
		for (int k = 1; k + 1 < points.size(); k++) {
			count += emit(builder, m, color, points.get(0), points.get(k), points.get(k + 1));
		}
		return count;
	}

	/** The part of a convex polygon where the height is at least {@code sign} times the coordinate {@code axis}. */
	private static List<double[]> clip(List<double[]> points, int axis, double sign) {
		List<double[]> out = new ArrayList<>(points.size() + 1);
		for (int k = 0; k < points.size(); k++) {
			double[] a = points.get(k);
			double[] b = points.get((k + 1) % points.size());
			double fa = a[1] - sign * a[axis];
			double fb = b[1] - sign * b[axis];
			if (fa >= 0.0) {
				out.add(a);
			}
			if ((fa < 0.0) != (fb < 0.0)) {
				double t = fa / (fa - fb);
				out.add(new double[] {a[0] + t * (b[0] - a[0]), a[1] + t * (b[1] - a[1]), a[2] + t * (b[2] - a[2])});
			}
		}
		return out;
	}

	private static int emit(BufferBuilder builder, int[] m, int color, double[]... points) {
		for (double[] p : points) {
			builder.addVertex((float) (m[0] * p[0] + m[1] * p[1] + m[2] * p[2]), (float) (m[3] * p[0] + m[4] * p[1] + m[5] * p[2]),
				(float) (m[6] * p[0] + m[7] * p[1] + m[8] * p[2])).setColor(color);
		}
		return points.length;
	}
}

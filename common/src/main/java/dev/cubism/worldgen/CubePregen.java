package dev.cubism.worldgen;

import dev.cubism.cube.SeamLayout;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Deque;

/**
 * Generates the chunks of the cube, or of the spawn face and its rim, before the first player joins. Upstream also
 * reports the state of every chunk to its loading screen, which returns with the screens.
 */
public final class CubePregen {
	private static final TicketType<ChunkPos> TICKET = TicketType.create("cubism_pregen", Comparator.comparingLong(ChunkPos::toLong));
	private static final int IN_FLIGHT = 96;
	/** A larger cube is too many chunks to generate in advance. */
	public static final int MAX_DIAMETER_CHUNKS = 128;
	private static final int SPAWN_FACE_MARGIN = 4;

	private final ServerLevel level;
	private final long[] order;
	private final Deque<ChunkPos> inFlight = new ArrayDeque<>();
	private int next;
	private int done;

	private CubePregen(ServerLevel level, long[] order) {
		this.level = level;
		this.order = order;
	}

	public static CubePregen start(ServerLevel level, SeamLayout layout, CubeSettings settings, ChunkPos spawn) {
		if (settings.pregen() == CubeSettings.Pregen.OFF || settings.diameterChunks() > MAX_DIAMETER_CHUNKS) {
			return null;
		}
		return new CubePregen(level, columns(layout, settings.pregen(), layout.faceIndexAt(spawn.getMiddleBlockX())));
	}

	public static Vec3i[] viewAxes(Direction spawnFace) {
		Vec3i n = spawnFace.getNormal();
		Vec3i a = Arrays.stream(Direction.values()).map(Direction::getNormal)
			.filter(axis -> axis.getX() * n.getX() + axis.getY() * n.getY() + axis.getZ() * n.getZ() == 0).findFirst().orElseThrow();
		return new Vec3i[] {a, a.cross(n)};
	}

	/**
	 * Columns of the face regions to generate, in a square spiral out from the middle like the vanilla loading map. For
	 * the spawn face, a column is in when its surface point is at most the margin below the plane of the spawn face:
	 * that is the spawn face itself and a strip of each neighbor face along the shared edge. These columns come first,
	 * in a spiral over the loading screen view with the strips unfolded. The rest of a whole cube follows face by face.
	 */
	private static long[] columns(SeamLayout layout, CubeSettings.Pregen pregen, int spawnFace) {
		int side = layout.spacing / 16;
		int[] out = new int[3];
		Vec3i normal = SeamLayout.FACES[spawnFace].getNormal();
		Vec3i[] axes = viewAxes(SeamLayout.FACES[spawnFace]);
		int r = layout.radius;
		int minHeight = r - SPAWN_FACE_MARGIN * 16;
		LongArrayList columns = new LongArrayList();
		LongArrayList keys = new LongArrayList();
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			int minX = Math.floorDiv(layout.offsetX(face) - layout.spacing / 2, 16);
			int minZ = Math.floorDiv(-layout.spacing / 2, 16);
			for (int i = 0; i < side; i++) {
				for (int j = 0; j < side; j++) {
					int chunkX = minX + i;
					int chunkZ = minZ + j;
					double[] point = surfacePoint(layout, face, chunkX * 16 + 8, chunkZ * 16 + 8, out);
					double height = dot(point, normal);
					if (pregen == CubeSettings.Pregen.SPAWN_FACE && height < minHeight) {
						continue;
					}
					long key;
					if (height >= minHeight) {
						// The view unfolds a neighbor face into the plane of the spawn face, past the shared edge. A column
						// past the edge of its face keeps its own place here, so that it comes with the cells around it.
						layout.toCube(face, chunkX * 16 + 8, layout.centerY + r, chunkZ * 16 + 8, out);
						double[] place = {out[0], out[1] - layout.centerY, out[2]};
						double placeHeight = dot(place, normal);
						double u = dot(place, axes[0]);
						double v = dot(place, axes[1]);
						u += Math.abs(u) >= r ? Math.signum(u) * (r - placeHeight) : 0.0;
						v += Math.abs(v) >= r ? Math.signum(v) * (r - placeHeight) : 0.0;
						key = spiral(0, Math.floorDiv((int) Math.round(u), 16), Math.floorDiv((int) Math.round(-v), 16));
					} else {
						int rank = face == spawnFace ? 0 : SeamLayout.FACES[face] == SeamLayout.FACES[spawnFace].getOpposite() ? 2 : 1;
						key = spiral(1 + rank * SeamLayout.FACES.length + face, i - side / 2, j - side / 2);
					}
					columns.add(ChunkPos.asLong(chunkX, chunkZ));
					keys.add(key);
				}
			}
		}
		Integer[] sorted = new Integer[columns.size()];
		Arrays.setAll(sorted, i -> i);
		Arrays.sort(sorted, Comparator.comparingLong(keys::getLong));
		long[] order = new long[sorted.length];
		for (int i = 0; i < sorted.length; i++) {
			order[i] = columns.getLong(sorted[i]);
		}
		return order;
	}

	/**
	 * Point on the cube surface under a storage column, in cube coordinates relative to the cube center. A column past the edge of its face, in
	 * the atmosphere of the wedge, takes the nearest point of the face, so that it generates with the edge.
	 */
	private static double[] surfacePoint(SeamLayout layout, int face, int sx, int sz, int[] out) {
		int r = layout.radius;
		int x = Math.clamp(sx - layout.offsetX(face), -r, r);
		int z = Math.clamp(sz, -r, r);
		layout.toCube(face, layout.offsetX(face) + x, layout.centerY + r, z, out);
		return new double[] {out[0], out[1] - layout.centerY, out[2]};
	}

	private static double dot(double[] point, Vec3i axis) {
		return point[0] * axis.getX() + point[1] * axis.getY() + point[2] * axis.getZ();
	}

	/**
	 * Sort key of cell ({@code x}, {@code y}) in a group, with the middle of the group between cells -1 and 0. Cells go
	 * by square ring out from the middle, and around each ring clockwise on the screen from the top.
	 */
	private static long spiral(int group, int x, int y) {
		int dx = 2 * x + 1;
		int dy = 2 * y + 1;
		long ring = Math.max(Math.abs(dx), Math.abs(dy));
		double angle = Math.atan2(dx, -dy);
		long turn = Math.round((angle < 0.0 ? angle + 2.0 * Math.PI : angle) / (2.0 * Math.PI) * ((1 << 20) - 1));
		return ((long) group << 40) | (ring << 20) | turn;
	}

	public int total() {
		return this.order.length;
	}

	public int done() {
		return this.done;
	}

	/** One step, between runs of the chunk tasks. True when every chunk is generated. */
	public boolean tick() {
		ServerChunkCache chunks = this.level.getChunkSource();
		this.inFlight.removeIf(pos -> {
			if (chunks.getChunkNow(pos.x, pos.z) == null) {
				return false;
			}
			chunks.removeRegionTicket(TICKET, pos, 0, pos);
			this.done++;
			return true;
		});
		while (this.inFlight.size() < IN_FLIGHT && this.next < this.order.length) {
			ChunkPos pos = new ChunkPos(this.order[this.next++]);
			chunks.addRegionTicket(TICKET, pos, 0, pos);
			this.inFlight.add(pos);
		}
		// Applies the tickets and unloads the finished chunks.
		chunks.tick(() -> true, false);
		return this.done == this.order.length;
	}
}

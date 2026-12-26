package dev.cubism.spike;

import dev.cubism.cube.SeamLayout;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** THROWAWAY (Phase 4): a tiny cube with hand-built terrain on the UP and EAST faces. */
public final class Spike {
	public static final boolean ENABLED = Boolean.getBoolean("cubism.spike");
	public static final int UP = 0;
	public static final int EAST = 1;
	public static final SeamLayout LAYOUT = new SeamLayout(7);

	/** True for a chunk X in the region of the EAST face, which is far outside what the client keeps. */
	public static boolean isNeighborChunk(int chunkX) {
		int blockX = chunkX * 16 + 8;
		return blockX > LAYOUT.spacing / 2 && blockX < LAYOUT.spacing * 3 / 2;
	}

	public static void build(ServerLevel level) {
		face(level, UP, Blocks.WHITE_CONCRETE.defaultBlockState(), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
		face(level, EAST, Blocks.ORANGE_CONCRETE.defaultBlockState(), Blocks.YELLOW_CONCRETE.defaultBlockState());
	}

	private static void face(ServerLevel level, int face, BlockState a, BlockState b) {
		int r = LAYOUT.radius;
		int off = LAYOUT.offsetX(face);
		int top = LAYOUT.surfaceY;
		for (int u = -r; u <= r; u++) {
			for (int w = -r; w <= r; w++) {
				for (int y = top - 10; y <= top; y++) {
					BlockState state = ((u >> 3) + (w >> 3) & 1) == 0 ? a : b;
					// A blue line at constant cube Z. It must run unbroken from one face over the edge onto the other.
					if (Math.floorMod(w, 24) < 2) {
						state = Blocks.BLUE_CONCRETE.defaultBlockState();
					}
					put(level, face, off + u, y, w, state);
				}
			}
		}
		// Features near the edge that the faces share: toward +X on UP, and the storage -X side on EAST.
		int near = face == UP ? r - 14 : -r + 14;
		for (int h = 1; h <= 12; h++) {
			put(level, face, off + near, top + h, 6, Blocks.OAK_LOG.defaultBlockState());
		}
		put(level, face, off + near, top + 13, 6, Blocks.GLOWSTONE.defaultBlockState());
		for (int du = 0; du < 7; du++) {
			for (int w = -20; w < -13; w++) {
				put(level, face, off + near - 3 + du, top, w, Blocks.WATER.defaultBlockState());
			}
		}
		for (int h = 1; h <= 4; h++) {
			for (int w = 14; w < 20; w++) {
				put(level, face, off + near, top + h, w, Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState());
				put(level, face, off + near + (face == UP ? -5 : 5), top + h, w, Blocks.OAK_LEAVES.defaultBlockState()
					.setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
			}
		}
	}

	private static void put(ServerLevel level, int face, int x, int y, int z, BlockState state) {
		if (LAYOUT.insideWedge(x, y, z)) {
			level.setBlock(new BlockPos(x, y, z), state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
		}
	}

	/** Every chunk of the EAST face with one chunk around it, so that the section compiler finds all neighbors. */
	public static int[] neighborChunkRange() {
		int off = LAYOUT.offsetX(EAST);
		int r = LAYOUT.radius;
		return new int[] {(off - r >> 4) - 1, (off + r >> 4) + 1, (-r >> 4) - 1, (r >> 4) + 1};
	}

	public static void forceLoad(ServerLevel level) {
		int[] range = neighborChunkRange();
		for (int x = range[0]; x <= range[1]; x++) {
			for (int z = range[2]; z <= range[3]; z++) {
				level.setChunkForced(x, z, true);
			}
		}
		for (int x = -5; x <= 4; x++) {
			for (int z = -5; z <= 4; z++) {
				level.setChunkForced(x, z, true);
			}
		}
	}

	public static void send(ServerLevel level, ServerPlayer player) {
		int[] range = neighborChunkRange();
		for (int x = range[0]; x <= range[1]; x++) {
			for (int z = range[2]; z <= range[3]; z++) {
				player.connection.send(new ClientboundLevelChunkWithLightPacket(level.getChunk(x, z), level.getLightEngine(), null, null));
			}
		}
	}
}

package dev.cubism.network;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.platform.Platform;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CubeNetworking {
	private CubeNetworking() {}

	/**
	 * Tells the client the shape of the cube of every cube level of the server. A level that is not in it has no cube,
	 * such as the vanilla Nether of a world made before the cube Nether.
	 */
	public record SeamPayload(Map<ResourceKey<Level>, SeamLayout.Shape> cubes) implements CustomPacketPayload {
		public static final Type<SeamPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, "seam"));
		private static final StreamCodec<ByteBuf, SeamLayout.Shape> SHAPE_CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SeamLayout.Shape::diameterChunks,
			ByteBufCodecs.VAR_INT, SeamLayout.Shape::edgeRounding,
			ByteBufCodecs.VAR_INT, SeamLayout.Shape::deepslateDepth,
			ByteBufCodecs.VAR_INT, SeamLayout.Shape::coreDepth,
			ByteBufCodecs.BOOL, SeamLayout.Shape::nether,
			SeamLayout.Shape::new
		);
		public static final StreamCodec<RegistryFriendlyByteBuf, SeamPayload> CODEC = ByteBufCodecs.<RegistryFriendlyByteBuf, ResourceKey<Level>, SeamLayout.Shape, Map<ResourceKey<Level>, SeamLayout.Shape>>map(
			HashMap::new, ResourceKey.streamCodec(Registries.DIMENSION), SHAPE_CODEC
		).map(SeamPayload::new, SeamPayload::cubes);

		/** The layouts of the cubes, built as the server built them. */
		public Map<ResourceKey<Level>, SeamLayout> layouts() {
			Map<ResourceKey<Level>, SeamLayout> layouts = new HashMap<>();
			this.cubes.forEach((dimension, shape) -> layouts.put(dimension, SeamLayout.of(shape)));
			return layouts;
		}

		@Override
		public Type<SeamPayload> type() {
			return TYPE;
		}
	}

	/**
	 * A moving piston block next to a seam. The client runs piston moves itself, but it does not see the blocks across a
	 * seam, so it cannot make the moving blocks that come from or go to the next face.
	 */
	public record MovingBlockPayload(BlockPos pos, BlockState pistonState, BlockState movedState, Direction direction, boolean extending, boolean source)
		implements CustomPacketPayload {
		public static final Type<MovingBlockPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, "moving_block"));
		private static final StreamCodec<ByteBuf, BlockState> STATE = ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY);
		public static final StreamCodec<RegistryFriendlyByteBuf, MovingBlockPayload> CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, MovingBlockPayload::pos,
			STATE, MovingBlockPayload::pistonState,
			STATE, MovingBlockPayload::movedState,
			Direction.STREAM_CODEC, MovingBlockPayload::direction,
			ByteBufCodecs.BOOL, MovingBlockPayload::extending,
			ByteBufCodecs.BOOL, MovingBlockPayload::source,
			MovingBlockPayload::new
		);

		@Override
		public Type<MovingBlockPayload> type() {
			return TYPE;
		}
	}

	private record PendingMovingBlock(ServerLevel level, MovingBlockPayload payload) {}

	private static final List<PendingMovingBlock> PENDING_MOVING_BLOCKS = new ArrayList<>();

	/**
	 * Sends the moving block at the end of the level tick. The piston block event goes out when it runs, and the client
	 * runs the move itself, which ends or removes the moving blocks that it finds in front of the piston. A moving block
	 * that came before the event would be lost.
	 */
	public static void sendMovingBlock(ServerLevel level, PistonMovingBlockEntity moving) {
		PENDING_MOVING_BLOCKS.add(new PendingMovingBlock(level, new MovingBlockPayload(
			moving.getBlockPos(), moving.getBlockState(), moving.getMovedState(), moving.getDirection(), moving.isExtending(), moving.isSourcePiston()
		)));
	}

	private static Map<ResourceKey<Level>, SeamLayout.Shape> cubes(MinecraftServer server) {
		Map<ResourceKey<Level>, SeamLayout.Shape> cubes = new HashMap<>();
		for (ServerLevel level : server.getAllLevels()) {
			SeamLayout layout = SeamLayout.of(level);
			if (layout != null) {
				cubes.put(level.dimension(), layout.shape());
			}
		}
		return cubes;
	}

	/**
	 * Sends the shape of the cube with the level info of a join, a respawn or a change of dimension. ServerReplay builds
	 * each snapshot of a recording as a join of its own that the join event does not see, and it records only what goes
	 * through the connection of the player. A replay without this payload shows six wedges in a row.
	 */
	public static void sendSeam(ServerPlayer player, MinecraftServer server) {
		Map<ResourceKey<Level>, SeamLayout.Shape> cubes = cubes(server);
		if (!cubes.isEmpty()) {
			send(player, new SeamPayload(cubes));
		}
	}

	public static void send(ServerPlayer player, CustomPacketPayload payload) {
		if (Platform.INSTANCE.canReceive(player, payload.type())) {
			player.connection.send(new ClientboundCustomPayloadPacket(payload));
		}
	}

	public static void sendMovingBlocks(ServerLevel level) {
		if (PENDING_MOVING_BLOCKS.isEmpty()) {
			return;
		}
		PENDING_MOVING_BLOCKS.removeIf(pending -> {
			if (pending.level() != level) {
				return false;
			}
			for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(new ChunkPos(pending.payload().pos()), false)) {
				send(player, pending.payload());
			}
			return true;
		});
	}
}

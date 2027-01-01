package dev.cubism.neoforge.test;

import de.maxhenkel.voicechat.voice.server.ServerPlayerManager;
import dev.cubism.cube.SeamLayout;
import dev.cubism.platform.Platform;
import dev.cubism.seam.SeamInteraction;
import mcjty.lostcities.config.LostCityProfile;
import mcjty.lostcities.setup.Config;
import mcjty.lostcities.setup.Registration;
import mcjty.lostcities.varia.ChunkCoord;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.LostCityFeature;
import mcjty.lostcities.worldgen.highway.HighwayPlannerSettings;
import mcjty.lostcities.worldgen.highway.HubKey;
import mcjty.lostcities.worldgen.highway.IntercityHighwayPlanner;
import mcjty.lostcities.worldgen.lost.BuildingInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qouteall.imm_ptl.core.chunk_loading.ImmPtlChunkTracking;

/** Other mods across an edge. A test passes without its mod, see the -P names in build.gradle. */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class CompatTests {
	/** A player on the next face is some blocks away, and stored hundreds of blocks away. */
	@GameTest(template = "empty")
	public static void voicesCrossTheEdge(GameTestHelper helper) {
		if (!Platform.INSTANCE.isModLoaded("voicechat")) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int edge = 200 - layout.centerY;
		Vec3 speaker = new Vec3(edge - 3.5, 200.0, 0.5);
		// As the up face counts: 10 blocks past the edge and 20 down.
		BlockPos past = SeamInteraction.owner(layout, new BlockPos(edge + 10, 180, 0));
		helper.assertTrue(past.getX() != edge + 10, "the listener is not on the next face");
		ServerPlayer listener = helper.makeMockServerPlayerInLevel();
		listener.setPos(Vec3.atCenterOf(past));
		double stored = listener.position().distanceTo(speaker);
		boolean near = Voices.hears(level, speaker, listener, 48.0);
		boolean far = Voices.hears(level, speaker, listener, 15.0);
		level.getServer().getPlayerList().remove(listener);
		helper.assertTrue(stored > 48.0, "the listener is stored in range, so the test shows nothing");
		helper.assertTrue(near, "a player past the edge does not hear a voice 24 blocks away");
		helper.assertFalse(far, "a player past the edge hears a voice from beyond its range");
		helper.succeed();
	}

	/** The mod writes its blocks past the rule of the world generation, and the chunks past an edge belong to no face. */
	@GameTest(template = "empty")
	public static void citiesEndBeforeTheEdge(GameTestHelper helper) {
		if (!Platform.INSTANCE.isModLoaded("lostcities")) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int face = SeamLayout.indexOf(Direction.DOWN);
		int edge = (layout.offsetX(face) + layout.radius) >> 4;
		int outside = 0;
		Cities.turnOn(level);
		try {
			helper.assertTrue(Cities.isCity(level, edge - 2, 0), "there is no city in the chunk before the last one, so the test shows nothing");
			helper.assertFalse(Cities.isCity(level, edge - 1, 0), "a city stands in the chunk at the edge");
			helper.assertFalse(Cities.isCity(level, edge, 0), "a city stands past the edge");
			for (int chunkX = edge - 2; chunkX <= edge; chunkX++) {
				ChunkAccess chunk = level.getChunk(chunkX, 0);
				for (BlockPos pos : BlockPos.betweenClosed(
					chunk.getPos().getMinBlockX(), level.getMinBuildHeight(), 0, chunk.getPos().getMaxBlockX(), level.getMaxBuildHeight() - 1, 15
				)) {
					if (!chunk.getBlockState(pos).isAir() && !layout.insideWedge(pos.getX(), pos.getY(), pos.getZ())) {
						outside++;
					}
				}
			}
			helper.assertTrue(Cities.hasBuilt(level, edge - 2), "the mod built nothing in the last chunk of the city");
		} finally {
			Cities.turnOff();
		}
		helper.assertTrue(outside == 0, outside + " blocks of the city lie outside the wedge");
		helper.succeed();
	}

	/** Every place is a good city for this plan, so without the edges it joins the faces, which lie in a row. */
	@GameTest(template = "empty")
	public static void highwaysStayOnTheFace(GameTestHelper helper) {
		if (Platform.INSTANCE.isModLoaded("lostcities")) {
			ServerLevel level = helper.getLevel();
			SeamLayout layout = SeamLayout.of(level);
			int roads = Cities.highways(level, layout.offsetX(SeamLayout.FACES.length - 1) >> 4);
			helper.assertTrue(roads == 0, roads + " highways between places that are not on one face");
		}
		helper.succeed();
	}

	/** The mod loads chunks around the stored position, so it sent no other face, and a crossing sent everything again. */
	// The only mock player in 1.21.1 that the chunk map tracks. Its replacement comes with the test framework of NeoForge.
	@SuppressWarnings("removal")
	@GameTest(template = "empty", timeoutTicks = 400)
	public static void portalsKeepBothFaces(GameTestHelper helper) {
		if (!Platform.INSTANCE.isModLoaded("imm_ptl")) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int edge = 200 - layout.centerY;
		Vec3 up = new Vec3(edge - 1.5, 200.0, 0.5);
		// As the up face counts: 10 blocks past the edge and 20 down.
		Vec3 east = Vec3.atCenterOf(SeamInteraction.owner(layout, new BlockPos(edge + 10, 180, 0)));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.teleportTo(level, up.x, up.y, up.z, 0.0F, 0.0F);
		// The mod looks at a player every 13 ticks, and drops a chunk after up to 65.
		helper.runAfterDelay(20, () -> {
			boolean across = Portals.loads(player, east);
			player.teleportTo(level, east.x, east.y, east.z, 0.0F, 0.0F);
			helper.runAfterDelay(100, () -> {
				boolean here = Portals.loads(player, east);
				boolean behind = Portals.loads(player, up);
				boolean light = Portals.getsLight(player, east);
				level.getServer().getPlayerList().remove(player);
				helper.assertTrue(across, "the face across the edge is not loaded");
				helper.assertTrue(here, "the face of the player is not loaded after the crossing");
				helper.assertTrue(behind, "the crossing dropped the face behind the player");
				helper.assertTrue(light, "the player does not get the light changes at the edge");
				helper.succeed();
			});
		});
	}

	private static final class Portals {
		private static boolean loads(ServerPlayer player, Vec3 pos) {
			BlockPos block = BlockPos.containing(pos);
			var records = ImmPtlChunkTracking.getWatchRecordForChunk(player.level().dimension(), block.getX() >> 4, block.getZ() >> 4);
			return records != null && records.containsKey(player);
		}

		/** The mod sends light changes only for the chunks at the rim of the view, which those at an edge need not be. */
		private static boolean getsLight(ServerPlayer player, Vec3 pos) {
			BlockPos block = BlockPos.containing(pos);
			var record = ImmPtlChunkTracking.getWatchRecordForChunk(player.level().dimension(), block.getX() >> 4, block.getZ() >> 4).get(player);
			// The mock client takes no chunks, and the test server has a view distance of 0, which makes every chunk the rim.
			record.isLoadedToPlayer = true;
			record.isBoundary = false;
			return ImmPtlChunkTracking.getPlayersViewingChunk(player.level().dimension(), block.getX() >> 4, block.getZ() >> 4, true).contains(player);
		}
	}

	/** Loads the classes of the mod only when a test gets here. */
	private static final class Cities {
		/** No face of this cube is long enough for a highway. */
		private static int highways(ServerLevel level, int lastChunkX) {
			IntercityHighwayPlanner planner = new IntercityHighwayPlanner(
				level.getSeed(), level.dimension().location().toString(), HighwayPlannerSettings.fromProfile(new LostCityProfile("test", true)), (x, z) -> 1.0F
			);
			int roads = 0;
			int last = planner.getPlanningCell(lastChunkX, 0).planningCellX();
			for (int x = -2; x <= last + 2; x++) {
				for (int z = -2; z <= 2; z++) {
					roads += planner.getOwnedRoutes(new HubKey(x, z)).size();
				}
			}
			return roads;
		}

		private static void turnOn(ServerLevel level) {
			Config.registerLostCityDimension(level, level.dimension(), "onlycities");
		}

		private static void turnOff() {
			Config.resetProfileCache();
			LostCityFeature.globalDimensionInfoDirtyCounter++;
		}

		private static boolean isCity(ServerLevel level, int chunkX, int chunkZ) {
			IDimensionInfo info = Registration.LOSTCITY_FEATURE.get().getDimensionInfo(level);
			return BuildingInfo.isCityRaw(new ChunkCoord(level.dimension(), chunkX, chunkZ), info, info.getProfile());
		}

		/** The ground of a city is flat and at one of a few heights, so most of its chunk is not ground of the world. */
		private static boolean hasBuilt(ServerLevel level, int chunkX) {
			IDimensionInfo info = Registration.LOSTCITY_FEATURE.get().getDimensionInfo(level);
			BuildingInfo building = BuildingInfo.getBuildingInfo(new ChunkCoord(level.dimension(), chunkX, 0), info);
			int floor = building.getCityGroundLevel();
			int solid = 0;
			for (BlockPos pos : BlockPos.betweenClosed(chunkX << 4, floor - 1, 0, (chunkX << 4) + 15, floor - 1, 15)) {
				solid += level.getBlockState(pos).isAir() ? 0 : 1;
			}
			return building.isCity && solid > 200;
		}
	}

	/** Loads the classes of the mod only when a test gets here. */
	private static final class Voices {
		private static boolean hears(ServerLevel level, Vec3 speaker, ServerPlayer listener, double range) {
			return ServerPlayerManager.getPlayersInRange(level, speaker, range, null).contains(listener);
		}
	}
}

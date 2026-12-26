package dev.cubism.neoforge.clienttest;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.TurnedFaces;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A scripted run of the client, only with {@code -Dcubism.clienttest}: it makes a cube world, builds a floor that ends at
 * an edge and a wall below it, walks over the edge and back, saves screenshots, logs what it saw and quits.
 */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT)
public final class ClientDriver {
	private static final boolean ENABLED = Boolean.getBoolean("cubism.clienttest");
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");

	private static boolean created;
	private static int ticks;
	private static int face = -2;

	private ClientDriver() {
	}

	@SubscribeEvent
	public static void onTick(ClientTickEvent.Post event) {
		if (!ENABLED) {
			return;
		}
		Minecraft minecraft = Minecraft.getInstance();
		if (!created) {
			if (minecraft.screen instanceof TitleScreen || minecraft.screen instanceof AccessibilityOnboardingScreen) {
				created = true;
				createWorld(minecraft);
			}
			return;
		}
		if (minecraft.level == null || minecraft.player == null) {
			return;
		}
		SeamLayout layout = SeamLayout.of(minecraft.level);
		var player = minecraft.player;
		int now = layout == null ? -1 : SeamInteraction.regionFace(layout, player.getX(), player.getZ());
		if (now != face) {
			face = now;
			LOGGER.info("CLIENT face {} at {} tick {}", face < 0 ? "none" : SeamLayout.FACES[face], player.position(), ticks);
		}
		ticks++;
		// Hover while the floor is made, so the player does not fall off before there is one.
		if (ticks > 10 && ticks < 390) {
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			player.onUpdateAbilities();
		} else if (ticks == 390) {
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		}
		// The edge between UP and EAST is at x = 328 for y = 200. The floor ends there, and the wall goes down from it.
		if (ticks == 20) {
			minecraft.options.hideGui = true;
			command(minecraft, "gamemode creative");
			command(minecraft, "time set noon");
			command(minecraft, "gamerule doDaylightCycle false");
			command(minecraft, "tp @s 310 205 0.5 -90 20");
		} else if (ticks == 200) {
			var server = minecraft.getSingleplayerServer();
			server.execute(() -> build(server.overworld()));
			command(minecraft, "tp @s 327.6 200 0.5 -90 62");
		} else if (ticks == 400) {
			shot(minecraft, "1_before");
			LOGGER.info("CLIENT before {}", TurnedFaces.describe());
		} else if (ticks > 400 && ticks <= 470) {
			minecraft.options.keyUp.setDown(true);
			if (ticks % 5 == 0) {
				LOGGER.info("CLIENT walk {} pos {} yaw {} pitch {} ground {}", ticks, player.position(), player.getYRot(), player.getXRot(), player.onGround());
			}
		} else if (ticks == 471) {
			minecraft.options.keyUp.setDown(false);
		} else if (ticks == 500) {
			// Facing away from the edge, a little down.
			player.setYRot(-90.0F);
			player.setXRot(35.0F);
		} else if (ticks == 560) {
			shot(minecraft, "2_after");
			LOGGER.info("CLIENT at {} {}", player.position(), TurnedFaces.describe());
		} else if (ticks == 570) {
			player.setYRot(90.0F);
			player.setXRot(40.0F);
		} else if (ticks == 640) {
			shot(minecraft, "3_looking_back");
			LOGGER.info("CLIENT looking back {}", TurnedFaces.describe());
		} else if (ticks > 640 && ticks <= 710) {
			minecraft.options.keyUp.setDown(true);
		} else if (ticks == 711) {
			minecraft.options.keyUp.setDown(false);
		} else if (ticks == 780) {
			shot(minecraft, "4_back");
			LOGGER.info("CLIENT done at {} {}", player.position(), TurnedFaces.describe());
		} else if (ticks == 800) {
			// From beyond the edge: the up face on top, the east face going down.
			command(minecraft, "tp @s 345 222 14 110 45");
		} else if (ticks > 801 && ticks < 1000) {
			player.getAbilities().flying = true;
			player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			player.onUpdateAbilities();
		} else if (ticks == 1000) {
			shot(minecraft, "5_edge");
			LOGGER.info("CLIENT edge view at {} {}", player.position(), TurnedFaces.describe());
		} else if (ticks == 1020) {
			// Natural terrain at the edge, where the sea of one face meets the other.
			minecraft.options.renderDistance().set(10);
			command(minecraft, "tp @s 235 130 40 115 38");
		} else if (ticks > 1021 && ticks < 1600) {
			player.getAbilities().flying = true;
			player.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
			player.onUpdateAbilities();
		} else if (ticks == 1600) {
			shot(minecraft, "6_terrain");
			LOGGER.info("CLIENT terrain view {}", TurnedFaces.describe());
		} else if (ticks == 1620) {
			minecraft.stop();
		}
	}

	private static void build(net.minecraft.server.level.ServerLevel level) {
		var white = net.minecraft.world.level.block.Blocks.WHITE_CONCRETE.defaultBlockState();
		var orange = net.minecraft.world.level.block.Blocks.ORANGE_CONCRETE.defaultBlockState();
		for (int z = -6; z <= 6; z++) {
			for (int x = 300; x <= 328; x++) {
				level.setBlock(new net.minecraft.core.BlockPos(x, 199, z), white, 3);
			}
			// Past the wedge of the up face: these reach the east face, turned.
			for (int y = 170; y <= 198; y++) {
				// A write across the seam is dropped while the chunk of the owner is not loaded.
				level.getChunk(SeamInteraction.owner(SeamLayout.of(level), new net.minecraft.core.BlockPos(328, y, z)));
				level.setBlock(new net.minecraft.core.BlockPos(328, y, z), orange, 3);
			}
		}
		for (int y = 200; y <= 204; y++) {
			level.setBlock(new net.minecraft.core.BlockPos(322, y, 4), net.minecraft.world.level.block.Blocks.BLUE_CONCRETE.defaultBlockState(), 3);
		}
		level.setBlock(new net.minecraft.core.BlockPos(328, 190, 3), net.minecraft.world.level.block.Blocks.GLOWSTONE.defaultBlockState(), 3);
		// A chest and an armor stand on the front of the wall, which is the ground of the east face.
		level.setBlock(new net.minecraft.core.BlockPos(329, 186, -2), net.minecraft.world.level.block.Blocks.CHEST.defaultBlockState(), 3);
		var layout = SeamLayout.of(level);
		int up = layout.faceIndexAt(0);
		int east = layout.faceIndexAt(SeamInteraction.owner(layout, new net.minecraft.core.BlockPos(328, 180, 0)).getX());
		var at = SeamInteraction.move(layout.motion(up, east), new net.minecraft.world.phys.Vec3(329.5, 182.5, -3.5));
		var stand = new net.minecraft.world.entity.decoration.ArmorStand(level, at.x, at.y, at.z);
		stand.setNoGravity(true);
		level.addFreshEntity(stand);
		LOGGER.info("CLIENT built, the wall reads {}", level.getBlockState(new net.minecraft.core.BlockPos(328, 180, 0)));
	}

	private static void shot(Minecraft minecraft, String name) {
		Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> {});
	}

	private static void command(Minecraft minecraft, String command) {
		minecraft.player.connection.sendCommand(command);
	}

	private static void createWorld(Minecraft minecraft) {
		minecraft.options.onboardAccessibility = false;
		minecraft.options.renderDistance().set(6);
		minecraft.options.pauseOnLostFocus = false;
		// The clouds lie between the camera and the test build.
		minecraft.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);
		var settings = new LevelSettings("clienttest" + System.currentTimeMillis(), GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
			new GameRules(), WorldDataConfiguration.DEFAULT);
		minecraft.createWorldOpenFlows().createFreshLevel(settings.levelName(), settings, new WorldOptions(8675309L, true, false),
			registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(CubismMod.CUBE_PRESET).value()
				.createWorldDimensions(), minecraft.screen);
	}
}

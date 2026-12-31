package dev.cubism.neoforge.clienttest;

import dev.cubism.compat.sable.ShipSeams;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.ShipTestCases;
import dev.cubism.seam.SeamInteraction;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.SubLevel;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of the scripted run with a ship of Sable: the player stands on it while it flies over the edge from the up
 * face to the east face, and then looks at it from the face that it left. The log gives how far the player moved on the
 * deck, the largest step of the player and of the ship on the cube in a tick, and whether the ship can be clicked.
 */
final class ShipDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final BlockPos DECK = new BlockPos(318, 206, 0);
	private static final int BOARD = 240;
	private static final int FLY = 330;
	private static final int FLY_TICKS = 110;
	private static final int AFTER = FLY + FLY_TICKS;

	private static int ticks;
	private static volatile ServerSubLevel ship;
	private static volatile double speed;
	private static Vec3 deckPlace;
	private static Vec3 lastPlayer;
	private static Vec3 lastShip;
	private static int lastRegion = -1;
	private static double slide;
	private static double playerStep;
	private static double shipStep;
	private static BlockPos clicked;

	private ShipDriver() {
	}

	static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		SeamLayout layout = SeamLayout.of(minecraft.level);
		ticks++;
		if (ticks > 10 && ticks < BOARD + 10 || ticks >= AFTER) {
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.setDeltaMovement(Vec3.ZERO);
			player.onUpdateAbilities();
		} else if (ticks == BOARD + 10) {
			player.getAbilities().flying = false;
			player.onUpdateAbilities();
		}
		if (ticks >= FLY && ticks < AFTER) {
			watch(minecraft, layout, player);
		}
		if (ticks >= AFTER + 60) {
			look(player, center(minecraft));
		}
		switch (ticks) {
			case 20 -> {
				minecraft.getTutorial().setStep(TutorialSteps.NONE);
				minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
				ClientDriver.command(minecraft, "gamemode creative");
				ClientDriver.command(minecraft, "time set noon");
				ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
				ClientDriver.command(minecraft, "tp @s 318.5 212 0.5 -90 30");
			}
			case 160 -> minecraft.getSingleplayerServer().execute(() -> {
				ServerLevel level = minecraft.getSingleplayerServer().overworld();
				build(level);
				ship = ShipTestCases.plate(level, DECK, 2);
				NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Post.class, event -> {
					if (ship != null && !ship.isRemoved()) {
						ShipTestCases.fly(level, ship, speed);
					}
				});
			});
			case BOARD -> ClientDriver.command(minecraft, "tp @s 318.5 207.2 0.5 -90 30");
			case FLY -> speed = 4.0;
			case FLY + 20 -> minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
			case FLY + 80 -> minecraft.options.setCameraType(CameraType.FIRST_PERSON);
			case AFTER -> {
				speed = 0.0;
				LOGGER.info("SHIP slide {} largest step of the player {} and the ship {}", slide, playerStep, shipStep);
				ClientDriver.command(minecraft, "attribute @s minecraft:player.block_interaction_range base set 30");
				ClientDriver.command(minecraft, "tp @s 326 208 -6 -50 35");
			}
			case AFTER + 70 -> {
				Vec3 shown = center(minecraft);
				LOGGER.info("SHIP seen from face {} at {}, its server region {}, looks at {} {} on ship {}", SeamInteraction.regionFace(layout, player.getX(), player.getZ()), shown,
					ShipSeams.region(layout, ship.logicalPose().position()), minecraft.hitResult.getType(), minecraft.hitResult.getLocation(),
					Sable.HELPER.getContaining(minecraft.level, minecraft.hitResult.getLocation()) != null);
				ClientDriver.shot(minecraft, "s9_other_face");
			}
			case AFTER + 72 -> {
				if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK) {
					clicked = hit.getBlockPos().immutable();
					minecraft.gameMode.startDestroyBlock(clicked, hit.getDirection());
				}
			}
			case AFTER + 85 -> {
				LOGGER.info("SHIP block {} broken by the click: {}", clicked,
					clicked != null && minecraft.getSingleplayerServer().overworld().getBlockState(clicked).isAir());
				LOGGER.info("SHIP stops");
				minecraft.stop();
			}
			default -> {
			}
		}
	}

	private static Vec3 center(Minecraft minecraft) {
		return shown(minecraft).logicalPose().transformPosition(Vec3.atCenterOf(ship.getPlot().getCenterBlock()));
	}

	private static ClientSubLevel shown(Minecraft minecraft) {
		return (ClientSubLevel) SubLevelContainer.getContainer(minecraft.level).getSubLevel(ship.getUniqueId());
	}

	private static void look(LocalPlayer player, Vec3 at) {
		player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, at);
	}

	private static void watch(Minecraft minecraft, SeamLayout layout, LocalPlayer player) {
		SubLevel tracked = Sable.HELPER.getTrackingSubLevel(player);
		int region = SeamInteraction.regionFace(layout, player.getX(), player.getZ());
		ClientSubLevel shown = shown(minecraft);
		Vec3 onDeck = shown.logicalPose().transformPositionInverse(player.getBoundingBox().getCenter());
		Vec3 middle = player.getBoundingBox().getCenter();
		Vec3 playerAt = layout.cubeOffset(region, middle.x, middle.y, middle.z);
		// The ship is in the frame of the region of the player, so it has the same place on the cube.
		Vec3 shipAt = layout.cubeOffset(region, shown.logicalPose().position().x(), shown.logicalPose().position().y(), shown.logicalPose().position().z());
		if (deckPlace == null) {
			deckPlace = onDeck;
		} else {
			if (shipAt.distanceTo(lastShip) > 0.5) {
				LOGGER.info("SHIP step {} at tick {}", shipAt.distanceTo(lastShip), ticks - FLY);
			}
			playerStep = Math.max(playerStep, playerAt.distanceTo(lastPlayer));
			shipStep = Math.max(shipStep, shipAt.distanceTo(lastShip));
		}
		slide = Math.max(slide, onDeck.distanceTo(deckPlace));
		lastPlayer = playerAt;
		lastShip = shipAt;
		int tick = ticks - FLY;
		if (tick % 10 == 0 || region != lastRegion) {
			LOGGER.info("SHIP tick {} player region {} at {} on the ship {} on ground {} moved on deck {}, ship at {}, server region {}", tick, region, playerAt,
				tracked == shown, player.onGround(), onDeck.subtract(deckPlace), shipAt, ShipSeams.region(layout, ship.logicalPose().position()));
			ClientDriver.shot(minecraft, "s_" + tick);
		}
		lastRegion = region;
	}

	private static void build(ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		for (int z = -12; z <= 12; z++) {
			for (int x = 306; x <= 328; x++) {
				set(level, layout, new BlockPos(x, 199, z), (x + z & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
			}
			for (int y = 180; y <= 198; y++) {
				set(level, layout, new BlockPos(328, y, z), (y + z & 1) == 0 ? Blocks.ORANGE_CONCRETE : Blocks.YELLOW_CONCRETE);
			}
		}
	}

	private static void set(ServerLevel level, SeamLayout layout, BlockPos pos, Block block) {
		// A write across the seam is dropped while the chunk of the owner is not loaded.
		level.getChunk(SeamInteraction.owner(layout, pos));
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}
}

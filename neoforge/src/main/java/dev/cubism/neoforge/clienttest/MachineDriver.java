package dev.cubism.neoforge.clienttest;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.track.TrackBlockOutline;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.CreateTestCases;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of the scripted run with Create: machines and a train at the edge between the up and east faces. The player
 * looks at them from both faces and then rides the train over the edge. The log gives the largest step of the player, of
 * its look and of the two carriages on the cube in a tick.
 */
final class MachineDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final int LOOK = 300;
	private static final int LAY = LOOK + 90;
	private static final int RIDE = LAY + 130;
	private static final int RIDE_TICKS = 155;
	private static final int AFTER = RIDE + RIDE_TICKS;

	private static int ticks;
	private static volatile Train train;
	private static volatile double speed;
	private static volatile boolean backing;
	private static Vec3 lastPlayer;
	private static Vec3 lastLook;
	private static final Vec3[] LAST = new Vec3[2];
	private static double playerStep;
	private static double lookStep;
	private static double carriageStep;

	private MachineDriver() {
	}

	static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ticks++;
		if (ticks > 10 && !player.isPassenger()) {
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.setDeltaMovement(Vec3.ZERO);
			player.onUpdateAbilities();
		}
		if (ticks > RIDE && ticks < AFTER) {
			watch(minecraft, player);
		}
		switch (ticks) {
			case 20 -> {
				minecraft.options.hideGui = true;
				minecraft.getTutorial().setStep(TutorialSteps.NONE);
				minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
				ClientDriver.command(minecraft, "gamemode creative");
				ClientDriver.command(minecraft, "time set noon");
				ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
				ClientDriver.command(minecraft, "tp @s 320.5 208 10.5 -140 35");
			}
			case 160 -> server(minecraft, level -> {
				floor(level);
				CreateTestCases.scene(level);
				NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Post.class, event -> {
					if (train == null) {
						train = CreateTestCases.sceneTrain(level);
						return;
					}
					CarriageContraptionEntity first = train.carriages.getFirst().anyAvailableEntity();
					if (backing && first != null && Math.abs(first.pitch) > 35.0F) {
						backing = false;
						speed = 0.0;
					}
					train.speed = speed;
					if (level.getGameTime() % 20 == 0) {
						CreateTestCases.feed(level);
					}
				});
			});
			case LOOK - 60 -> {
				if (train == null) {
					ticks--;
				}
			}
			case LOOK -> {
				LOGGER.info("MACHINE flywheel backend {}", dev.engine_room.flywheel.api.backend.BackendManager.currentBackend());
				ClientDriver.shot(minecraft, "m1_up_face");
				ClientDriver.command(minecraft, "tp @s 336 190 10 140 0");
			}
			case LOOK + 20 -> aim(minecraft, player, new Vec3(328.0, 198.0, 0.0));
			case LOOK + 40 -> {
				LOGGER.info("MACHINE looks from face {} at {}", region(minecraft, player.position()), player.position());
				ClientDriver.shot(minecraft, "m2_east_face");
				ClientDriver.command(minecraft, "tp @s 340 212 12 135 40");
			}
			case LOOK + 80 -> ClientDriver.shot(minecraft, "m3_corner");
			case LAY -> ClientDriver.command(minecraft, "tp @s 329.5 194 -7.5 0 0");
			case LAY + 20 -> server(minecraft, level -> CreateTestCases.pickTrack(level, level.players().getFirst()));
			case LAY + 30 -> aim(minecraft, player, CreateTestCases.LAID_TO);
			case LAY + 45 -> {
				ClientDriver.shot(minecraft, "m5_curve_preview");
				KeyMapping.click(minecraft.options.keyUse.getKey());
			}
			case LAY + 60 -> {
				LOGGER.info("MACHINE lays from face {}: {} curves", region(minecraft, player.position()), CreateTestCases.laidCurves(minecraft.level));
				ClientDriver.shot(minecraft, "m6_curve_laid");
				player.getInventory().setItem(player.getInventory().selected, ItemStack.EMPTY);
				// The outline of the curve that the player points at is a part of the display.
				minecraft.options.hideGui = false;
				aim(minecraft, player, CreateTestCases.LAID_ON);
			}
			case LAY + 70 -> {
				LOGGER.info("MACHINE points at curve {}", TrackBlockOutline.result);
				ClientDriver.shot(minecraft, "m7_curve_pointed_at");
				minecraft.options.keyAttack.setDown(true);
			}
			case LAY + 95 -> {
				minecraft.options.keyAttack.setDown(false);
				minecraft.options.hideGui = true;
				LOGGER.info("MACHINE broke it: {} curves", CreateTestCases.laidCurves(minecraft.level));
			}
			case RIDE - 30 -> server(minecraft, level -> {
				CarriageContraptionEntity carriage = train.carriages.getFirst().anyAvailableEntity();
				carriage.addSittingPassenger(level.players().getFirst(), 0);
			});
			case RIDE - 5 -> {
				player.setYRot(-90.0F);
				player.setXRot(20.0F);
				speed = 0.25;
			}
			case AFTER -> {
				speed = 0.0;
				LOGGER.info("MACHINE ride: largest step of the player {}, of a carriage {}, largest turn of the look {}", playerStep, carriageStep, lookStep);
				server(minecraft, level -> level.players().getFirst().stopRiding());
			}
			case AFTER + 10 -> {
				// Back until a carriage stands on the middle of the curve.
				backing = true;
				speed = -0.5;
				ClientDriver.command(minecraft, "tp @s 336 206 -12 0 0");
			}
			case AFTER + 90 -> {
				if (backing) {
					ticks--;
				}
				aim(minecraft, player, new Vec3(327.0, 199.0, 0.0));
			}
			case AFTER + 110 -> {
				LOGGER.info("MACHINE looks from face {}", region(minecraft, player.position()));
				ClientDriver.shot(minecraft, "m8_train_on_curve");
				ClientDriver.command(minecraft, "tp @s 330 193 -9 0 0");
			}
			case AFTER + 130 -> aim(minecraft, player, new Vec3(327.0, 199.0, 0.0));
			case AFTER + 140 -> {
				LOGGER.info("MACHINE looks from face {}", region(minecraft, player.position()));
				ClientDriver.shot(minecraft, "m9_train_across");
			}
			case AFTER + 150 -> {
				LOGGER.info("MACHINE stops");
				minecraft.stop();
			}
			default -> {
			}
		}
	}

	/** Looks at a place that is given in the frame of the up face. */
	private static void aim(Minecraft minecraft, LocalPlayer player, Vec3 target) {
		SeamLayout layout = SeamLayout.of(minecraft.level);
		Vec3 way = SeamInteraction.intoRegionOf(layout, target, player.getX(), player.getZ()).subtract(player.getEyePosition());
		player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
		player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
	}

	private static void server(Minecraft minecraft, java.util.function.Consumer<ServerLevel> task) {
		var server = minecraft.getSingleplayerServer();
		server.execute(() -> task.accept(server.overworld()));
	}

	private static int region(Minecraft minecraft, Vec3 pos) {
		return SeamInteraction.regionFace(SeamLayout.of(minecraft.level), pos.x, pos.z);
	}

	private static void watch(Minecraft minecraft, LocalPlayer player) {
		SeamLayout layout = SeamLayout.of(minecraft.level);
		int tick = ticks - RIDE;
		int face = region(minecraft, player.position());
		// The camera is that of the last frame, and with software rendering a frame can span some ticks.
		Vec3 playerAt = layout.cubeOffset(face, player.getX(), player.getY(), player.getZ());
		Vec3 forward = player.getViewVector(1.0F);
		int[] m = layout.rotation(face);
		Vec3 look = new Vec3(m[0] * forward.x + m[1] * forward.y + m[2] * forward.z, m[3] * forward.x + m[4] * forward.y + m[5] * forward.z,
			m[6] * forward.x + m[7] * forward.y + m[8] * forward.z);
		StringBuilder carriages = new StringBuilder();
		for (Entity entity : minecraft.level.entitiesForRendering()) {
			if (entity instanceof CarriageContraptionEntity carriage) {
				// The middle of the body, two blocks over the first bogey.
				Vec3 pos = carriage.toGlobalVector(new Vec3(0.5, 2.5, 0.5), 1.0F);
				Vec3 at = layout.cubeOffset(region(minecraft, pos), pos.x, pos.y, pos.z);
				int i = carriage.carriageIndex;
				if (LAST[i] != null) {
					carriageStep = Math.max(carriageStep, at.distanceTo(LAST[i]));
				}
				LAST[i] = at;
				carriages.append(String.format(" [%d face %d yaw %.1f pitch %.1f at %s]", i, region(minecraft, pos), carriage.yaw, carriage.pitch, at));
			}
		}
		if (lastPlayer != null) {
			double turned = Math.toDegrees(Math.acos(Math.min(1.0, look.dot(lastLook))));
			if (playerAt.distanceTo(lastPlayer) > 0.6 || turned > 12.0) {
				LOGGER.info("MACHINE step {} turn {} at tick {}", playerAt.distanceTo(lastPlayer), turned, tick);
			}
			playerStep = Math.max(playerStep, playerAt.distanceTo(lastPlayer));
			lookStep = Math.max(lookStep, turned);
		}
		lastPlayer = playerAt;
		lastLook = look;
		if (tick % 5 == 0 || tick > 30 && tick < 60) {
			LOGGER.info("MACHINE tick {} rides {} face {} at {} look {}{}", tick, player.isPassenger(), face, playerAt, look, carriages);
		}
		if (tick % 15 == 0) {
			ClientDriver.shot(minecraft, "m4_ride_" + tick);
		}
		if (tick == 40) {
			minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (tick == 70) {
			minecraft.options.setCameraType(CameraType.FIRST_PERSON);
		}
	}

	private static void floor(ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		for (int z = -12; z <= 12; z++) {
			for (int x = 304; x <= 327; x++) {
				set(level, layout, new BlockPos(x, 199, z), (x + z & 1) == 0 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
			}
			for (int y = 176; y <= 198; y++) {
				set(level, layout, new BlockPos(327, y, z), (y + z & 1) == 0 ? Blocks.ORANGE_CONCRETE : Blocks.YELLOW_CONCRETE);
			}
		}
	}

	private static void set(ServerLevel level, SeamLayout layout, BlockPos pos, Block block) {
		// A write across the seam is dropped while the chunk of the owner is not loaded.
		level.getChunk(SeamInteraction.owner(layout, pos));
		level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}
}

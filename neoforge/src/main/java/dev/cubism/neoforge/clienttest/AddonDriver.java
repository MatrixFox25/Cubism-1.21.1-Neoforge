package dev.cubism.neoforge.clienttest;

import dev.cubism.neoforge.test.AddonScenes;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of the scripted run with the add-ons of Create at the edge between the up and east faces: the player looks at
 * the scene of each loaded one from both faces and from the corner, and then links two blocks with the keys.
 */
final class AddonDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final int FIRST = 240;
	private static final int EACH = 180;
	private static final int RIDE = 130;

	private static int ticks;
	private static volatile boolean laid;
	private static List<AddonScenes.Scene> scenes = List.of();
	private static List<AddonScenes.Ride> rides = List.of();

	private AddonDriver() {
	}

	private static void hold(Minecraft minecraft, ItemStack stack) {
		MachineDriver.server(minecraft, level -> level.players().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	private static void use(Minecraft minecraft) {
		LOGGER.info("ADDON uses {} on {} at face {}", minecraft.player.getMainHandItem(),
			minecraft.hitResult instanceof BlockHitResult hit ? hit.getType() + " " + minecraft.level.getBlockState(hit.getBlockPos()) : minecraft.hitResult, MachineDriver.region(minecraft, minecraft.player.position()));
		KeyMapping.click(minecraft.options.keyUse.getKey());
	}

	private static int z(int scene) {
		return -10 + 6 * scene;
	}

	/** Some links are entities, which are found only when those of their chunk are loaded. */
	private static void lay(ServerLevel level) {
		if (laid || !Stream.of(20, 37).flatMap(x -> Stream.of(new ChunkPos(x, -1), new ChunkPos(x, 0))).allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()))) {
			return;
		}
		layAll(level, false);
		laid = true;
	}

	private static void layAll(ServerLevel level, boolean linked) {
		for (int i = 0; i < scenes.size(); i++) {
			scenes.get(i).lay(level, z(i), linked);
		}
	}

	static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ticks++;
		int ride = ticks - FIRST - EACH * scenes.size();
		if (ticks > 10 && (rides.isEmpty() || ride < 0)) {
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.setDeltaMovement(Vec3.ZERO);
			player.onUpdateAbilities();
		}
		switch (ticks) {
			case 20 -> {
				scenes = AddonScenes.loaded();
				rides = AddonScenes.rides();
				minecraft.options.hideGui = true;
				minecraft.getTutorial().setStep(TutorialSteps.NONE);
				minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
				ClientDriver.command(minecraft, "gamemode creative");
				ClientDriver.command(minecraft, "time set noon");
				ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
				ClientDriver.command(minecraft, "tp @s 319 205 -1 0 0");
			}
			case 130 -> MachineDriver.server(minecraft, MachineDriver::floor);
			case 140 -> {
				if (!laid) {
					ticks--;
					MachineDriver.server(minecraft, AddonDriver::lay);
				}
			}
			case 155 -> MachineDriver.server(minecraft, level -> layAll(level, true));
			default -> {
				if (ticks >= FIRST && (ticks - FIRST) / EACH < scenes.size()) {
					show(minecraft, player, (ticks - FIRST) / EACH, (ticks - FIRST) % EACH);
				} else if (ticks > FIRST && ride < RIDE * rides.size()) {
					ride(minecraft, player, rides.get(ride / RIDE), ride % RIDE);
				} else if (ticks > FIRST && ride == RIDE * rides.size()) {
					LOGGER.info("ADDON stops");
					minecraft.stop();
				}
			}
		}
	}

	private static void show(Minecraft minecraft, LocalPlayer player, int i, int tick) {
		AddonScenes.Scene scene = scenes.get(i);
		int z = z(i);
		boolean own = scene.ends() != null;
		switch (tick) {
			case 0 -> {
				hold(minecraft, own ? ItemStack.EMPTY : scene.item().get());
				ClientDriver.command(minecraft, "tp @s 321 203 " + (z - 3) + " 0 0");
			}
			case 15 -> LinkDriver.aim(minecraft, player, new Vec3(327.5, 200.5, z + 0.5));
			case 25 -> {
				shot(minecraft, scene, "1_up_face");
				ClientDriver.command(minecraft, "tp @s 331 193 " + (z - 3) + " 0 0");
			}
			case 40 -> LinkDriver.aim(minecraft, player, new Vec3(328.5, 199.0, z + 0.5));
			case 50 -> {
				LOGGER.info("ADDON looks from face {}", MachineDriver.region(minecraft, player.position()));
				shot(minecraft, scene, "2_east_face");
				ClientDriver.command(minecraft, "tp @s 331 203 " + (z - 3) + " 0 0");
			}
			case 65 -> LinkDriver.aim(minecraft, player, new Vec3(326.5, 198.5, z + 0.5));
			case 75 -> {
				shot(minecraft, scene, "3_corner");
				if (own) {
					hold(minecraft, scene.item().get());
					ClientDriver.command(minecraft, "tp @s 328.0 200.6 " + (z + 1) + " 0 0");
				}
			}
			case 90 -> LinkDriver.aim(minecraft, player, new Vec3(326.5, 202.2, z + 2.5));
			case 100, 140 -> {
				if (own) {
					use(minecraft);
				}
			}
			case 105 -> {
				// The link ends on the next face.
				if (own) {
					ClientDriver.command(minecraft, "tp @s 330.0 201.0 " + (z - 0.5) + " 0 0");
				}
			}
			case 120 -> LinkDriver.aim(minecraft, player, new Vec3(330.2, 198.5, z + 2.5));
			case 135 -> {
				if (own) {
					shot(minecraft, scene, "4_preview");
				}
			}
			case 141 -> {
				// Cogwheels are chained in a loop, which ends at the first one.
				if (scene.loop()) {
					ClientDriver.command(minecraft, "tp @s 328.0 200.6 " + (z + 1) + " 0 0");
				}
			}
			case 147 -> {
				if (scene.loop()) {
					LinkDriver.aim(minecraft, player, new Vec3(326.5, 202.2, z + 2.5));
				}
			}
			case 153 -> {
				if (scene.loop()) {
					use(minecraft);
				}
			}
			case 155 -> {
				// From here the whole link is in view.
				if (own) {
					ClientDriver.command(minecraft, "tp @s 331.5 203.5 " + (z - 0.5) + " 0 0");
				}
			}
			case 162 -> LinkDriver.aim(minecraft, player, new Vec3(328.0, 200.0, z + 2.5));
			case 170 -> {
				if (own) {
					shot(minecraft, scene, "5_linked");
				}
			}
			default -> {
			}
		}
	}

	/** First the view of the rider, then it goes again with the camera behind it. */
	private static void ride(Minecraft minecraft, LocalPlayer player, AddonScenes.Ride ride, int tick) {
		if (tick == 0) {
			ClientDriver.command(minecraft, "gamemode survival");
		}
		if (tick == 5 || tick == 70) {
			minecraft.options.setCameraType(tick == 5 ? CameraType.FIRST_PERSON : CameraType.THIRD_PERSON_BACK);
			int z = z(IntStream.range(0, scenes.size()).filter(i -> scenes.get(i).mod().equals(ride.mod())).findFirst().orElseThrow());
			MachineDriver.server(minecraft, level -> ride.start(level, z));
		} else if (tick > 5) {
			LOGGER.info("ADDON rides {} at {} {} on face {} looks {} {}", ride.mod(), tick, player.position(), MachineDriver.region(minecraft, player.position()), player.getYRot(), player.getXRot());
			if (tick % 65 > 10 && tick % 65 < 52 && tick % 5 == 0) {
				ClientDriver.shot(minecraft, "r_" + ride.mod() + "_" + (100 + tick));
			}
		}
	}

	private static void shot(Minecraft minecraft, AddonScenes.Scene scene, String name) {
		ClientDriver.shot(minecraft, "w_" + scene.mod() + "_" + name);
	}
}

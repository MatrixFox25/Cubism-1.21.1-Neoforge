package dev.cubism.neoforge.clienttest;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorInteractionHandler;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRidingHandler;
import dev.cubism.client.CubeFlight;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.CreateLinkTestCases;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of the scripted run with the belts and chains of Create at the edge between the up and east faces. The player looks
 * at them from both faces, lays a belt and a chain with the keys, and rides the chain over the edge.
 */
final class LinkDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final int BELT = 400;
	private static final int CHAIN = BELT + 120;
	private static final int RIDE = CHAIN + 150;
	private static final BlockPos UP = new BlockPos(323, 208, 10);
	private static final BlockPos EAST = new BlockPos(336, 195, 10);

	private static int ticks;
	private static Vec3 last;
	private static double step;
	private static boolean riding;

	private LinkDriver() {
	}

	private static BlockPos real(Minecraft minecraft, BlockPos pos) {
		return SeamInteraction.owner(SeamLayout.of(minecraft.level), pos);
	}

	private static void hold(Minecraft minecraft, ItemStack stack) {
		MachineDriver.server(minecraft, level -> level.players().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	/** Near the edge the camera stands along the leaning up of the view, which moves it off the eye of vanilla. */
	private static void aim(Minecraft minecraft, LocalPlayer player, Vec3 target) {
		Vec3 way = SeamInteraction.intoRegionOf(SeamLayout.of(minecraft.level), target, player.getX(), player.getZ())
			.subtract(CubeFlight.eyePosition(player, 1.0F, player.getEyePosition()));
		player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
		player.setXRot((float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
	}

	private static void use(Minecraft minecraft) {
		LOGGER.info("LINK uses {} on {} from {} at face {}", minecraft.player.getMainHandItem(), minecraft.hitResult instanceof BlockHitResult hit ? hit.getType() + " " + hit.getBlockPos() : minecraft.hitResult,
			minecraft.player.getEyePosition(), MachineDriver.region(minecraft, minecraft.player.position()));
		KeyMapping.click(minecraft.options.keyUse.getKey());
	}

	private static ChainConveyorBlockEntity conveyor(Minecraft minecraft, BlockPos pos) {
		return (ChainConveyorBlockEntity) minecraft.level.getBlockEntity(real(minecraft, pos));
	}

	private static String belts(Minecraft minecraft) {
		StringBuilder belts = new StringBuilder();
		for (BlockPos pos : new BlockPos[] {new BlockPos(326, 200, -5), new BlockPos(327, 200, -5), new BlockPos(328, 200, -5), new BlockPos(328, 199, -5)}) {
			belts.append(minecraft.level.getBlockEntity(real(minecraft, pos)) instanceof BeltBlockEntity belt ? " " + belt.index + "/" + belt.beltLength : " -");
		}
		return belts.toString();
	}

	static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ticks++;
		riding = ChainConveyorRidingHandler.ridingChainConveyor != null;
		if (ticks > 10 && !riding) {
			player.getAbilities().flying = player.getAbilities().mayfly;
			player.setDeltaMovement(Vec3.ZERO);
			player.onUpdateAbilities();
		}
		switch (ticks) {
			case 20 -> {
				minecraft.options.hideGui = true;
				minecraft.getTutorial().setStep(TutorialSteps.NONE);
				minecraft.options.chatVisibility().set(ChatVisiblity.HIDDEN);
				ClientDriver.command(minecraft, "gamemode creative");
				ClientDriver.command(minecraft, "time set noon");
				ClientDriver.command(minecraft, "gamerule doDaylightCycle false");
				ClientDriver.command(minecraft, "tp @s 321 206 6 -140 35");
			}
			case 160 -> MachineDriver.server(minecraft, level -> {
				MachineDriver.floor(level);
				CreateLinkTestCases.scene(level);
				NeoForge.EVENT_BUS.addListener(EventPriority.NORMAL, false, ServerTickEvent.Post.class, event -> {
					if (level.getGameTime() % 20 == 0) {
						CreateLinkTestCases.feed(level, (int) (level.getGameTime() / 20));
					}
				});
			});
			case 230 -> MachineDriver.server(minecraft, CreateLinkTestCases::station);
			case 290 -> aim(minecraft, player, new Vec3(328.0, 200.0, 2.0));
			case 300 -> {
				LOGGER.info("LINK flywheel backend {}", dev.engine_room.flywheel.api.backend.BackendManager.currentBackend());
				ClientDriver.shot(minecraft, "l1_up_face");
				ClientDriver.command(minecraft, "tp @s 334 193 6 0 0");
			}
			case 320 -> aim(minecraft, player, new Vec3(328.0, 199.0, 2.0));
			case 335 -> {
				LOGGER.info("LINK looks from face {}", MachineDriver.region(minecraft, player.position()));
				ClientDriver.shot(minecraft, "l2_east_face");
				ClientDriver.command(minecraft, "tp @s 332.5 203.5 6 0 0");
			}
			case 355 -> aim(minecraft, player, new Vec3(328.0, 200.0, 2.0));
			case 370 -> {
				ClientDriver.shot(minecraft, "l3_corner");
				ClientDriver.command(minecraft, "tp @s 336 204 -8 0 0");
			}
			case 385 -> aim(minecraft, player, new Vec3(327.0, 199.0, -9.0));
			case BELT -> {
				ClientDriver.shot(minecraft, "l4_station");
				ClientDriver.command(minecraft, "tp @s 327 202 -6.5 0 0");
				hold(minecraft, AllItems.BELT_CONNECTOR.asStack());
			}
			case BELT + 15 -> aim(minecraft, player, new Vec3(326.5, 200.5, -4.5));
			case BELT + 25 -> use(minecraft);
			case BELT + 35 -> aim(minecraft, player, new Vec3(328.5, 199.5, -4.5));
			case BELT + 55 -> {
				ClientDriver.shot(minecraft, "l5_belt_preview");
				use(minecraft);
			}
			case BELT + 75 -> {
				LOGGER.info("LINK laid a belt:{}", belts(minecraft));
				ClientDriver.shot(minecraft, "l6_belt_laid");
				hold(minecraft, ItemStack.EMPTY);
				aim(minecraft, player, new Vec3(328.5, 199.4, -4.5));
			}
			case BELT + 85 -> minecraft.options.keyAttack.setDown(true);
			case BELT + 95 -> {
				minecraft.options.keyAttack.setDown(false);
				LOGGER.info("LINK broke the belt:{}", belts(minecraft));
			}
			case CHAIN -> {
				ClientDriver.command(minecraft, "tp @s 323.5 210.5 12.5 0 0");
				hold(minecraft, new ItemStack(Items.CHAIN, 64));
			}
			case CHAIN + 15 -> aim(minecraft, player, Vec3.atCenterOf(UP));
			case CHAIN + 25 -> use(minecraft);
			case CHAIN + 30 -> ClientDriver.command(minecraft, "tp @s 338.5 195.5 12.5 0 0");
			case CHAIN + 45 -> aim(minecraft, player, Vec3.atCenterOf(EAST));
			case CHAIN + 60 -> {
				ClientDriver.shot(minecraft, "l7_chain_preview");
				use(minecraft);
			}
			case CHAIN + 75 -> {
				LOGGER.info("LINK laid a chain: {} and {}, speeds {} and {}", conveyor(minecraft, UP).connections.size(), conveyor(minecraft, EAST).connections.size(),
					conveyor(minecraft, UP).getSpeed(), conveyor(minecraft, EAST).getSpeed());
				hold(minecraft, ItemStack.EMPTY);
				ClientDriver.command(minecraft, "tp @s 338 207 0 0 0");
				MachineDriver.server(minecraft, CreateLinkTestCases::pack);
			}
			case CHAIN + 95 -> aim(minecraft, player, new Vec3(329.5, 201.5, 10.0));
			case CHAIN + 110 -> {
				ClientDriver.shot(minecraft, "l8_chain");
				hold(minecraft, AllItems.WRENCH.asStack());
				ClientDriver.command(minecraft, "tp @s 325.5 204.2 10.5 0 0");
			}
			case RIDE - 10 -> {
				if (conveyor(minecraft, UP).connectionStats == null || conveyor(minecraft, UP).connectionStats.isEmpty()) {
					throw new IllegalStateException("no chain between the conveyors");
				}
				var stats = conveyor(minecraft, UP).connectionStats.values().iterator().next();
				aim(minecraft, player, stats.start().lerp(stats.end(), 0.15));
			}
			case RIDE -> {
				LOGGER.info("LINK points at the chain of {}", ChainConveyorInteractionHandler.selectedLift);
				minecraft.options.hideGui = false;
				ClientDriver.shot(minecraft, "l9_chain_pointed_at");
				player.getAbilities().flying = false;
				player.onUpdateAbilities();
				use(minecraft);
			}
			case RIDE + 40, RIDE + 80, RIDE + 120, RIDE + 160 -> ClientDriver.shot(minecraft, "l10_ride_" + (ticks - RIDE));
			case RIDE + 170 -> {
				LOGGER.info("LINK ride: largest step {}, on the chain {}, at face {}", step, riding, MachineDriver.region(minecraft, player.position()));
				LOGGER.info("LINK stops");
				minecraft.stop();
			}
			default -> {
			}
		}
		if (ticks > RIDE && riding) {
			SeamLayout layout = SeamLayout.of(minecraft.level);
			int face = MachineDriver.region(minecraft, player.position());
			// The middle of the player, about which a crossing turns the body.
			Vec3 at = layout.cubeOffset(face, player.getX(), player.getY() + player.getBbHeight() / 2.0, player.getZ());
			if (last != null) {
				step = Math.max(step, at.distanceTo(last));
			}
			last = at;
			if ((ticks - RIDE) % 5 == 0) {
				LOGGER.info("LINK tick {} face {} at {}, on {} at {}", ticks - RIDE, face, at, ChainConveyorRidingHandler.ridingConnection, ChainConveyorRidingHandler.chainPosition);
			}
		}
	}
}

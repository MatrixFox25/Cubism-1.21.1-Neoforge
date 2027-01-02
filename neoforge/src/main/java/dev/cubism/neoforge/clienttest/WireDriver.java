package dev.cubism.neoforge.clienttest;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.PowerGridTestCases;
import dev.cubism.seam.SeamInteraction;
import java.util.Comparator;
import java.util.stream.Stream;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.tutorial.TutorialSteps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.collections.ModdedItems;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The part of the scripted run with the wires of Create: Power Grid at the edge between the up and east faces. The player
 * looks at them from both faces, hangs a wire and lays one along the ground with the keys, and cuts that past the edge.
 */
final class WireDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");
	private static final int LAY = 420;
	private static final int ALONG = LAY + 110;
	private static final int CUT = ALONG + 120;
	private static final int HANGING = CUT + 110;

	private static int ticks;
	private static volatile boolean laid;

	private WireDriver() {
	}

	private static void hold(Minecraft minecraft, ItemStack stack) {
		MachineDriver.server(minecraft, level -> level.players().getFirst().setItemInHand(InteractionHand.MAIN_HAND, stack));
	}

	private static String target(Minecraft minecraft) {
		return minecraft.hitResult instanceof BlockHitResult hit ? hit.getType() + " " + hit.getBlockPos()
			: minecraft.hitResult instanceof EntityHitResult hit ? hit.getEntity().getClass().getSimpleName() + " at " + hit.getLocation() : "nothing";
	}

	private static void use(Minecraft minecraft) {
		LOGGER.info("WIRE uses {} on {} at face {}", minecraft.player.getMainHandItem(), target(minecraft), MachineDriver.region(minecraft, minecraft.player.position()));
		KeyMapping.click(minecraft.options.keyUse.getKey());
	}

	/** The wires that start near z = -8, with their ends where they show on the up face. */
	private static String wires(Minecraft minecraft) {
		SeamLayout layout = SeamLayout.of(minecraft.level);
		StringBuilder wires = new StringBuilder();
		for (var entity : minecraft.level.entitiesForRendering()) {
			if (!(entity instanceof BaseWireEntity) || SeamInteraction.intoRegionOf(layout, entity.position(), 327.0, 0.0).z > -5.0) {
				continue;
			}
			wires.append("\n  ").append(entity.getClass().getSimpleName()).append(" in face ").append(MachineDriver.region(minecraft, entity.position()));
			if (entity instanceof HangingWireEntity wire) {
				wires.append(" from ").append(SeamInteraction.intoRegionOf(layout, wire.terminalPos1, 327.0, 0.0)).append(" to ")
					.append(SeamInteraction.move(layout.motion(MachineDriver.region(minecraft, entity.position()), MachineDriver.region(minecraft, new Vec3(327.0, 0.0, 0.0))), wire.terminalPos2));
			} else if (entity instanceof BlockWireEntity wire) {
				wires.append(" from ").append(SeamInteraction.intoRegionOf(layout, wire.position(), 327.0, 0.0)).append(", ").append(wire.getTotalLength()).append(" long");
			}
		}
		return wires.toString();
	}

	/** A wire is found again for its next click only when the entities of its chunk are loaded, which takes longer with more mods. */
	private static void lay(ServerLevel level) {
		if (laid || !Stream.of(new ChunkPos(20, -1), new ChunkPos(20, 0), new ChunkPos(37, -1), new ChunkPos(37, 0)).allMatch(chunk -> level.areEntitiesLoaded(chunk.toLong()))) {
			return;
		}
		PowerGridTestCases.scene(level);
		laid = true;
	}

	private static int count(Iterable<Entity> entities) {
		int wires = 0;
		for (Entity entity : entities) {
			wires += entity instanceof BaseWireEntity ? 1 : 0;
		}
		return wires;
	}

	static void tick(Minecraft minecraft) {
		LocalPlayer player = minecraft.player;
		ticks++;
		if (ticks > 10) {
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
				ClientDriver.command(minecraft, "tp @s 319 205 -1 0 0");
			}
			case 160 -> MachineDriver.server(minecraft, MachineDriver::floor);
			case 170 -> {
				if (!laid) {
					ticks--;
					MachineDriver.server(minecraft, WireDriver::lay);
				}
			}
			case 280 -> {
				MachineDriver.server(minecraft, level -> LOGGER.info("WIRE the server has {} wires", count(level.getAllEntities())));
				LOGGER.info("WIRE the client has {} wires", count(minecraft.level.entitiesForRendering()));
			}
			case 290 -> LinkDriver.aim(minecraft, player, new Vec3(328.0, 200.0, 2.0));
			case 300 -> {
				ClientDriver.shot(minecraft, "w1_up_face");
				ClientDriver.command(minecraft, "tp @s 333 191 -1 0 0");
			}
			case 320 -> LinkDriver.aim(minecraft, player, new Vec3(328.0, 199.0, 2.0));
			case 335 -> {
				LOGGER.info("WIRE looks from face {}", MachineDriver.region(minecraft, player.position()));
				ClientDriver.shot(minecraft, "w2_east_face");
				ClientDriver.command(minecraft, "tp @s 334 205 -4 0 0");
			}
			case 355 -> LinkDriver.aim(minecraft, player, new Vec3(327.0, 199.0, 2.5));
			case 370 -> {
				ClientDriver.shot(minecraft, "w3_corner");
				ClientDriver.command(minecraft, "tp @s 333 207 9 0 0");
			}
			// The places that the wires are stored at are out of this view.
			case 385 -> LinkDriver.aim(minecraft, player, new Vec3(330.0, 196.0, 3.0));
			case 400 -> ClientDriver.shot(minecraft, "w4_far_ends");
			case LAY -> {
				ClientDriver.command(minecraft, "tp @s 328.7 200.8 -9.5 0 0");
				hold(minecraft, ModdedItems.WIRE.asStack(64));
			}
			case LAY + 15 -> LinkDriver.aim(minecraft, player, new Vec3(327.5, 201.4, -7.5));
			case LAY + 25 -> use(minecraft);
			case LAY + 35 -> LinkDriver.aim(minecraft, player, new Vec3(329.4, 199.5, -7.5));
			case LAY + 55 -> {
				ClientDriver.shot(minecraft, "w5_hanging_preview");
				use(minecraft);
			}
			case LAY + 75 -> {
				LOGGER.info("WIRE hung a wire:{}", wires(minecraft));
				ClientDriver.shot(minecraft, "w6_hung");
			}
			case LAY + 80 -> LinkDriver.aim(minecraft, player, new Vec3(327.5, 201.4, -7.5));
			case ALONG - 15 -> use(minecraft);
			case ALONG -> LinkDriver.aim(minecraft, player, new Vec3(328.0, 198.6, -8.9));
			case ALONG + 20 -> {
				ClientDriver.shot(minecraft, "w7_ground_preview");
				use(minecraft);
			}
			case ALONG + 35 -> ClientDriver.command(minecraft, "tp @s 330.5 197.5 -10.5 0 0");
			case ALONG + 50 -> LinkDriver.aim(minecraft, player, new Vec3(328.0, 196.6, -9.2));
			case ALONG + 70 -> {
				LOGGER.info("WIRE goes on at face {}", MachineDriver.region(minecraft, player.position()));
				ClientDriver.shot(minecraft, "w8_ground_preview_east");
				use(minecraft);
			}
			case ALONG + 90 -> {
				LOGGER.info("WIRE laid a wire:{}", wires(minecraft));
				ClientDriver.shot(minecraft, "w9_laid");
				hold(minecraft, ModdedItems.WIRE_CUTTER.asStack());
			}
			case CUT, CUT + 25 -> cutAt(minecraft, player, ticks == CUT ? 0.3 : 0.7);
			case CUT + 12, CUT + 37 -> use(minecraft);
			case CUT + 55 -> {
				LOGGER.info("WIRE cut the wire:{}", wires(minecraft));
				ClientDriver.shot(minecraft, "w10_cut");
				hold(minecraft, ItemStack.EMPTY);
			}
			case HANGING -> pointAtHanging(minecraft, player);
			case HANGING + 10 -> {
				LOGGER.info("WIRE points at {} from face {}", target(minecraft), MachineDriver.region(minecraft, player.position()));
				ClientDriver.command(minecraft, "tp @s 328.7 200.8 -9.5 0 0");
			}
			case HANGING + 25 -> pointAtHanging(minecraft, player);
			case HANGING + 35 -> {
				LOGGER.info("WIRE points at {} from face {}", target(minecraft), MachineDriver.region(minecraft, player.position()));
				hold(minecraft, ModdedItems.CORD.asStack(16));
				ClientDriver.command(minecraft, "tp @s 325 204.5 4.7 0 0");
			}
			case HANGING + 50 -> LinkDriver.aim(minecraft, player, new Vec3(324.5, 203.2, 7.5));
			case HANGING + 60 -> ClientDriver.shot(minecraft, "w11_lights");
			case HANGING + 70 -> {
				LOGGER.info("WIRE stops");
				minecraft.stop();
			}
			default -> {
			}
		}
	}

	/** Aims at a place on the longest piece of the wire that the player laid. */
	private static void cutAt(Minecraft minecraft, LocalPlayer player, double part) {
		for (var entity : minecraft.level.entitiesForRendering()) {
			if (entity instanceof BlockWireEntity wire && SeamInteraction.intoRegionOf(SeamLayout.of(minecraft.level), wire.position(), 327.0, 0.0).z < -5.0) {
				BlockWireEntity.Point last = wire.segments.stream().max(Comparator.comparingInt(point -> point.gridLength)).orElseThrow();
				aimFrom(minecraft, player, wire.position(), last.start.add(last.vector().scale(part)));
			}
		}
	}

	private static void pointAtHanging(Minecraft minecraft, LocalPlayer player) {
		for (var entity : minecraft.level.entitiesForRendering()) {
			if (entity instanceof HangingWireEntity wire && SeamInteraction.intoRegionOf(SeamLayout.of(minecraft.level), wire.position(), 327.0, 0.0).z < -5.0) {
				aimFrom(minecraft, player, wire.position(), wire.position().add(0.0, wire.curveParams.apply(0.0), 0.0));
			}
		}
	}

	/** A place past the wedge in the frame of a wire, as the player sees it. */
	private static void aimFrom(Minecraft minecraft, LocalPlayer player, Vec3 wire, Vec3 place) {
		int[] m = SeamInteraction.regionMotion(SeamLayout.of(minecraft.level), wire.x, wire.z, player.getX(), player.getZ());
		LinkDriver.aim(minecraft, player, m == null ? place : SeamInteraction.move(m, place));
	}
}

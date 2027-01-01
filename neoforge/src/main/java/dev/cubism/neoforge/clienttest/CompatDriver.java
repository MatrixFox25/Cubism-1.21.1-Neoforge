package dev.cubism.neoforge.clienttest;

import com.mojang.blaze3d.platform.InputConstants;
import com.sonicether.soundphysics.SoundPhysics;
import com.sonicether.soundphysics.SoundPhysicsMod;
import com.sonicether.soundphysics.utils.LevelAccessUtils;
import de.maxhenkel.voicechat.voice.client.AudioChannel;
import de.maxhenkel.voicechat.voice.client.ClientVoicechat;
import de.maxhenkel.voicechat.voice.client.speaker.Speaker;
import de.maxhenkel.voicechat.voice.common.LocationSoundPacket;
import de.maxhenkel.voicechat.voice.common.SoundPacket;
import dev.cubism.cube.SeamLayout;
import dev.cubism.platform.Platform;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xaero.common.minimap.waypoints.Waypoint;
import xaero.hud.entity.EntityUtils;
import xaero.hud.minimap.BuiltInHudModules;
import xaero.hud.minimap.waypoint.WaypointColor;
import xaero.hud.minimap.waypoint.render.world.WaypointWorldRenderReader;
import xaero.map.WorldMapSession;
import xaero.map.entity.util.EntityUtil;
import xaero.map.teleport.MapTeleporter;

import java.lang.reflect.Proxy;
import java.util.UUID;

/**
 * The part of the edge scenes that looks at maps and sound mods. Each part is a class of its own and runs only with its
 * mod, so that the others do not load. The place that all of them look at is on the east face, past the edge.
 */
final class CompatDriver {
	private static final Logger LOGGER = LoggerFactory.getLogger("cubism-clienttest");

	/** The block above the ground of the east face, as the up face counts and as it is stored. */
	private static final BlockPos SHOWN = new BlockPos(329, 194, 0);
	private static final int STEP = 40;

	private static int ticks;

	private CompatDriver() {
	}

	private static boolean has(String mod) {
		return Platform.INSTANCE.isModLoaded(mod);
	}

	private static BlockPos stored(Minecraft minecraft) {
		return SeamInteraction.owner(SeamLayout.of(minecraft.level), SHOWN);
	}

	/** Returns true while a scene runs. The player looks at the place from the up face when it starts. */
	static boolean running(Minecraft minecraft) {
		int step = ticks / STEP;
		boolean first = ticks++ % STEP == 0;
		if (!first) {
			return true;
		}
		switch (step) {
			case 0 -> {
				LOGGER.info("EDGE mods look at {} stored {}", SHOWN, stored(minecraft));
				back(minecraft);
			}
			case 1 -> {
				if (has("xaerominimap")) {
					Minimap.waypoint(minecraft);
				}
				if (has("sound_physics_remastered")) {
					Sound.trace(minecraft);
				}
				if (has("voicechat")) {
					Voice.play(minecraft);
				}
			}
			case 2 -> {
				ClientDriver.shot(minecraft, "m1_waypoint");
				if (has("xaerominimap")) {
					Minimap.teleport(minecraft);
				}
			}
			case 3 -> {
				landed(minecraft, "waypoint", has("xaerominimap"));
				back(minecraft);
			}
			case 4 -> {
				if (has("xaeroworldmap")) {
					WorldMap.teleport(minecraft, stored(minecraft), null);
				}
			}
			case 5 -> {
				landed(minecraft, "map", has("xaeroworldmap"));
				if (has("xaeroworldmap")) {
					WorldMap.open();
				}
			}
			case 6 -> {
				ClientDriver.shot(minecraft, "m2_world_map");
				minecraft.setScreen(null);
				if (has("xaeroworldmap")) {
					WorldMap.teleport(minecraft, nether(), Level.NETHER);
				}
			}
			case 9 -> {
				if (has("xaeroworldmap")) {
					ServerPlayer player = minecraft.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
					LOGGER.info("EDGE map teleport to the Nether {} landed in {} at {}", nether(), player.level().dimension().location(), player.position());
					ClientDriver.command(minecraft, "execute in minecraft:overworld run tp @s 322 204 -3 -90 25");
				}
			}
			case 12 -> back(minecraft);
			default -> {
			}
		}
		return step < 13;
	}

	/** What the maps take for the place of the player, which is in space now. */
	static void space(Minecraft minecraft) {
		if (has("xaerominimap")) {
			LOGGER.info("EDGE minimap has the player of {} at {}", minecraft.player.position(), Minimap.player(minecraft));
		}
		if (has("xaeroworldmap")) {
			LOGGER.info("EDGE world map has the player of {} at {}", minecraft.player.position(), WorldMap.player(minecraft));
		}
	}

	private static void back(Minecraft minecraft) {
		ClientDriver.command(minecraft, "tp @s 333 206 6 144 59");
	}

	private static void landed(Minecraft minecraft, String what, boolean ran) {
		if (ran) {
			LOGGER.info("EDGE {} teleport to {} landed at {}", what, stored(minecraft), minecraft.player.position());
		}
	}

	/** A place on the east face of the Nether. */
	private static BlockPos nether() {
		SeamLayout nether = SeamLayout.ofClientLevel(Level.NETHER);
		return BlockPos.containing(nether.cubeToStorage(nether.radius + 40.0, 0.0, 10.0));
	}

	private static final class Minimap {
		private static Waypoint waypoint;

		private static void waypoint(Minecraft minecraft) {
			BlockPos stored = stored(minecraft);
			waypoint = new Waypoint(stored.getX(), stored.getY(), stored.getZ(), "East face", "E", WaypointColor.RED);
			BuiltInHudModules.MINIMAP.getCurrentSession().getWorldManager().getCurrentWorld().getCurrentWaypointSet().add(waypoint);
			var reader = new WaypointWorldRenderReader(null);
			LOGGER.info("EDGE waypoint {} shows at {} {} {}", stored, reader.getRenderX(waypoint, null, 1.0F), reader.getRenderY(waypoint, null, 1.0F),
				reader.getRenderZ(waypoint, null, 1.0F));
		}

		private static void teleport(Minecraft minecraft) {
			var session = BuiltInHudModules.MINIMAP.getCurrentSession();
			session.getWaypointSession().getTeleport().teleportToWaypoint(waypoint, session.getWorldManager().getCurrentWorld(), null, false);
		}

		private static Vec3 player(Minecraft minecraft) {
			return EntityUtils.getEntityPos(minecraft.player, 1.0F);
		}
	}

	private static final class WorldMap {
		private static void teleport(Minecraft minecraft, BlockPos to, @Nullable ResourceKey<Level> dimension) {
			new MapTeleporter().teleport(null, WorldMapSession.getCurrentSession().getMapProcessor().getMapWorld(), to.getX(), to.getY(), to.getZ(), dimension);
		}

		private static void open() {
			KeyMapping.click(InputConstants.getKey("key.keyboard.m"));
		}

		private static Vec3 player(Minecraft minecraft) {
			return EntityUtil.getEntityPos(minecraft.player, 1.0F);
		}
	}

	private static final class Sound {
		private static void trace(Minecraft minecraft) {
			SoundPhysicsMod.CONFIG.debugLogging.set(true);
			// The ground of the east face under the place, which the rays of the up face meet at the same coordinates.
			BlockPos ground = SHOWN.west();
			var clone = LevelAccessUtils.getClientLevelProxy(minecraft);
			SoundPhysicsMod.CONFIG.unsafeLevelAccess.set(true);
			var live = LevelAccessUtils.getClientLevelProxy(minecraft);
			SoundPhysicsMod.CONFIG.unsafeLevelAccess.set(false);
			LOGGER.info("EDGE rays meet {} in the copy of the level, {} in the level, stored {}", clone.getBlockState(ground), live.getBlockState(ground),
				minecraft.level.getBlockState(SeamInteraction.owner(SeamLayout.of(minecraft.level), ground)));
			Vec3 stored = Vec3.atCenterOf(stored(minecraft));
			SoundPhysics.processSound(0, stored.x, stored.y, stored.z, SoundSource.BLOCKS, BuiltInRegistries.SOUND_EVENT.getKey(SoundEvents.ANVIL_LAND));
			// And one through the sound engine, on a real source.
			minecraft.getSoundManager().play(new SimpleSoundInstance(SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 1.0F, 1.0F, minecraft.level.random, stored(minecraft)));
		}
	}

	private static final class Voice {
		/** Without a second player and a microphone, the packet goes straight to the channel that plays it. */
		private static void play(Minecraft minecraft) {
			try {
				var channel = new AudioChannel(new ClientVoicechat(), null, null, UUID.randomUUID());
				var speaker = AudioChannel.class.getDeclaredField("speaker");
				speaker.setAccessible(true);
				speaker.set(channel, Proxy.newProxyInstance(CompatDriver.class.getClassLoader(), new Class<?>[] {Speaker.class}, (proxy, method, args) -> {
					LOGGER.info("EDGE voice {} {}", method.getName(), args == null ? "" : java.util.Arrays.asList(args).subList(1, args.length));
					return null;
				}));
				var write = AudioChannel.class.getDeclaredMethod("writeToSpeaker", SoundPacket.class, short[].class);
				write.setAccessible(true);
				Vec3 stored = Vec3.atCenterOf(stored(minecraft));
				write.invoke(channel, new LocationSoundPacket(UUID.randomUUID(), UUID.randomUUID(), new short[960], stored, 48.0F, null), new short[960]);
				LOGGER.info("EDGE voice sent from {}", stored);
			} catch (ReflectiveOperationException e) {
				LOGGER.error("EDGE voice failed", e);
			}
		}
	}
}

package dev.cubism.neoforge;

import dev.cubism.client.CubismClient;
import dev.cubism.seam.ItemAim;
import dev.cubism.worldgen.PlanetMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ConfigurationTask;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import java.util.function.Consumer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import dev.cubism.gravity.GravityLock;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
import net.neoforged.neoforge.event.level.SleepFinishedTimeEvent;
import dev.cubism.time.CubeTime;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.block.piston.PistonMovingBlockEntity;
import net.minecraft.world.level.block.piston.MovingPistonBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.BlockPos;
import dev.cubism.seam.SeamTrackingView;
import dev.cubism.worldgen.structure.LegLanding;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamLight;
import dev.cubism.network.CubeNetworking;
import dev.cubism.cube.SeamLayout;
import dev.cubism.CubismMod;
import dev.cubism.neoforge.test.WorldVerifier;
import dev.cubism.platform.Platform;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The entry point of the port. It grows back toward the upstream one as the shared code is ported. */
@Mod(CubismNeoForge.MOD_ID)
public final class CubismNeoForge {
	static final String MOD_ID = "cubism";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public CubismNeoForge(IEventBus modBus) {
		modBus.addListener((RegisterEvent event) -> CubismMod.register(event.getRegistryKey()));
		modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
			for (CubismMod.TabEntry entry : CubismMod.tabEntries()) {
				if (entry.tab().equals(event.getTabKey())) {
					event.insertAfter(new ItemStack(entry.after()), new ItemStack(entry.item()), CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
				}
			}
		});
		modBus.addListener(CubismNeoForge::registerPayloads);
		modBus.addListener((RegisterConfigurationTasksEvent event) -> {
			if (CubeNetworking.hasCube(ServerLifecycleHooks.getCurrentServer())) {
				event.register(new ProtocolTask(event.getListener()));
			}
		});
		NeoForge.EVENT_BUS.addListener((SleepFinishedTimeEvent event) -> {
			ServerLevel level = (ServerLevel) event.getLevel();
			int ticks = CubeTime.ticksToSleeperMorning(level, level.getDayTime());
			if (ticks >= 0) {
				event.setTimeAddition(level.getDayTime() + ticks);
			}
		});
		NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent event) -> PlanetMap.fillGrassColors());
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> PlanetMap.clear());
		NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> CubismMod.registerCommands(event.getDispatcher()));
		NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
			if (event.getEntity() instanceof ServerPlayer player) {
				CubeNetworking.onJoin(player, player.getServer());
			}
		});
		NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> GravityLock.tickBoots(event.getEntity()));
		// Gunpowder and dragon breath turn these into splash and lingering potions, as for every potion.
		NeoForge.EVENT_BUS.addListener((RegisterBrewingRecipesEvent event) -> {
			event.getBuilder().addMix(Potions.AWKWARD, Items.SHULKER_SHELL, GravityLock.STEADFAST_POTION);
			event.getBuilder().addMix(GravityLock.STEADFAST_POTION, Items.REDSTONE, GravityLock.LONG_STEADFAST_POTION);
		});
		NeoForge.EVENT_BUS.addListener((ChunkEvent.Load event) -> {
			if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk) {
				SeamLight.onChunkLoad(level, chunk);
				LegLanding.onChunkLoad(level, chunk.getPos());
			}
		});
		NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
			if (event.getLevel() instanceof ServerLevel level) {
				SeamCrossing.tick(level);
				CubeNetworking.sendMovingBlocks(level);
				if (level.getGameTime() % SeamTrackingView.REFRESH_TICKS == 0) {
					SeamTrackingView.refreshTickets(level);
				}
			}
		});
		LOGGER.info("Cubism backport {} loaded", Platform.INSTANCE.modVersion());
		if (Boolean.getBoolean("cubism.verify")) {
			WorldVerifier.register();
		}
	}

	/**
	 * The payloads are optional so that a client without Cubism can still join a server without a cube, as on Fabric.
	 * {@link ProtocolTask} turns it away from a cube world with a message.
	 */
	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1").optional();
		registrar.configurationToClient(CubeNetworking.ProtocolPayload.TYPE, CubeNetworking.ProtocolPayload.CODEC, (payload, context) -> {
			Component reason = CubismClient.protocolMismatch(payload);
			if (reason != null) {
				context.disconnect(reason);
			}
		});
		registrar.playToServer(CubeNetworking.ItemEyePayload.TYPE, CubeNetworking.ItemEyePayload.CODEC,
			(payload, context) -> ItemAim.receive(context.player(), payload.sequence(), payload.offset()));
		registrar.playToClient(CubeNetworking.SeamPayload.TYPE, CubeNetworking.SeamPayload.CODEC, (payload, context) -> CubismClient.onSeam(payload));
		registrar.playToClient(CubeNetworking.MovingBlockPayload.TYPE, CubeNetworking.MovingBlockPayload.CODEC, (payload, context) -> CubismClient.onMovingBlock(payload));
		registrar.playToClient(CubeNetworking.PlanetPayload.TYPE, CubeNetworking.PlanetPayload.CODEC, (payload, context) -> CubismClient.onPlanet(payload));
	}

	/** Sends the protocol version while the client configures, or turns away a client without Cubism. */
	private record ProtocolTask(ServerConfigurationPacketListener listener) implements ICustomConfigurationTask {
		private static final ConfigurationTask.Type TYPE = new ConfigurationTask.Type(ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, "protocol"));

		@Override
		public void run(Consumer<CustomPacketPayload> sender) {
			if (!this.listener.hasChannel(CubeNetworking.ProtocolPayload.TYPE)) {
				this.listener.disconnect(CubeNetworking.missingModMessage());
				return;
			}
			sender.accept(CubeNetworking.protocolPayload());
			this.listener.finishCurrentTask(TYPE);
		}

		@Override
		public ConfigurationTask.Type type() {
			return TYPE;
		}
	}
}

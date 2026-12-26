package dev.cubism.neoforge;

import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.Items;
import dev.cubism.gravity.GravityLock;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.level.ChunkEvent;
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
		modBus.addListener(CubismNeoForge::registerPayloads);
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

	/** Both sides need the mod, and the version of the registrar keeps different formats apart. */
	private static void registerPayloads(RegisterPayloadHandlersEvent event) {
		PayloadRegistrar registrar = event.registrar("1");
		registrar.playToClient(CubeNetworking.SeamPayload.TYPE, CubeNetworking.SeamPayload.CODEC,
			(payload, context) -> SeamLayout.setClient(payload.layouts()));
		registrar.playToClient(CubeNetworking.MovingBlockPayload.TYPE, CubeNetworking.MovingBlockPayload.CODEC, (payload, context) -> {
			Level level = context.player().level();
			BlockPos pos = payload.pos();
			// A move that the client ran itself already has its moving block. A new one would restart the animation.
			if (level.getBlockEntity(pos) instanceof PistonMovingBlockEntity own && own.getMovedState() == payload.movedState()
				&& own.getDirection() == payload.direction() && own.isExtending() == payload.extending()) {
				return;
			}
			// The payload comes before the block update of the same tick.
			level.setBlock(pos, payload.pistonState(), Block.UPDATE_CLIENTS);
			level.setBlockEntity(MovingPistonBlock.newMovingBlockEntity(
				pos, payload.pistonState(), payload.movedState(), payload.direction(), payload.extending(), payload.source()));
		});
	}
}

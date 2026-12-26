package dev.cubism.neoforge;

import dev.cubism.platform.Platform;
import net.neoforged.fml.common.Mod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The entry point of the port. It grows back toward the upstream one as the shared code is ported. */
@Mod(CubismNeoForge.MOD_ID)
public final class CubismNeoForge {
	static final String MOD_ID = "cubism";
	private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public CubismNeoForge() {
		LOGGER.info("Cubism backport {} loaded", Platform.INSTANCE.modVersion());
		// THROWAWAY (Phase 4)
		if (dev.cubism.spike.Spike.ENABLED && net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) {
			var bus = net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
			bus.addListener(dev.cubism.spike.SpikeDriver::onTick);
			bus.addListener(dev.cubism.spike.SpikeDriver::onFrame);
			bus.addListener(dev.cubism.spike.TurnedFaceRenderer::onStage);
		}
	}
}

package dev.cubism.neoforge;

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
		LOGGER.info("Cubism backport {} loaded", Platform.INSTANCE.modVersion());
		if (Boolean.getBoolean("cubism.verify")) {
			WorldVerifier.register();
		}
	}
}

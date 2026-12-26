package dev.cubism.neoforge;

import dev.cubism.platform.Platform;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

import java.nio.file.Path;

public final class NeoForgePlatform implements Platform {
	/** The mixin config plugin asks before {@link ModList} exists, so this reads the list of mods that FML found to load. */
	@Override
	public boolean isModLoaded(String id) {
		return FMLLoader.getLoadingModList().getModFileById(id) != null;
	}

	@Override
	public boolean isModVersionBelow(String id, String version) {
		ModFileInfo file = FMLLoader.getLoadingModList().getModFileById(id);
		return file != null && file.getMods().stream().filter(mod -> mod.getModId().equals(id)).findFirst()
				.map(mod -> mod.getVersion().compareTo(new DefaultArtifactVersion(version)) < 0).orElse(false);
	}

	@Override
	public Path gameDir() {
		return FMLPaths.GAMEDIR.get();
	}

	@Override
	public Path configDir() {
		return FMLPaths.CONFIGDIR.get();
	}

	@Override
	public boolean isDevelopmentEnvironment() {
		return !FMLLoader.isProduction();
	}

	@Override
	public boolean canReceive(ServerPlayer player, CustomPacketPayload.Type<?> type) {
		return player.connection.hasChannel(type);
	}

	@Override
	public String modVersion() {
		return ModList.get().getModContainerById(CubismNeoForge.MOD_ID).orElseThrow().getModInfo().getVersion().toString();
	}
}

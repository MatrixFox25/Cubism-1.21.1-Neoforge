package dev.cubism.neoforge.test;

import de.maxhenkel.voicechat.voice.server.ServerPlayerManager;
import dev.cubism.cube.SeamLayout;
import dev.cubism.platform.Platform;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Other mods across an edge. A test passes without its mod, see the -P names in build.gradle. */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class CompatTests {
	/** A player on the next face is some blocks away, and stored hundreds of blocks away. */
	@GameTest(template = "empty")
	public static void voicesCrossTheEdge(GameTestHelper helper) {
		if (!Platform.INSTANCE.isModLoaded("voicechat")) {
			helper.succeed();
			return;
		}
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int edge = 200 - layout.centerY;
		Vec3 speaker = new Vec3(edge - 3.5, 200.0, 0.5);
		// As the up face counts: 10 blocks past the edge and 20 down.
		BlockPos past = SeamInteraction.owner(layout, new BlockPos(edge + 10, 180, 0));
		helper.assertTrue(past.getX() != edge + 10, "the listener is not on the next face");
		ServerPlayer listener = helper.makeMockServerPlayerInLevel();
		listener.setPos(Vec3.atCenterOf(past));
		double stored = listener.position().distanceTo(speaker);
		boolean near = Voices.hears(level, speaker, listener, 48.0);
		boolean far = Voices.hears(level, speaker, listener, 15.0);
		level.getServer().getPlayerList().remove(listener);
		helper.assertTrue(stored > 48.0, "the listener is stored in range, so the test shows nothing");
		helper.assertTrue(near, "a player past the edge does not hear a voice 24 blocks away");
		helper.assertFalse(far, "a player past the edge hears a voice from beyond its range");
		helper.succeed();
	}

	/** Loads the classes of the mod only when a test gets here. */
	private static final class Voices {
		private static boolean hears(ServerLevel level, Vec3 speaker, ServerPlayer listener, double range) {
			return ServerPlayerManager.getPlayersInRange(level, speaker, range, null).contains(listener);
		}
	}
}

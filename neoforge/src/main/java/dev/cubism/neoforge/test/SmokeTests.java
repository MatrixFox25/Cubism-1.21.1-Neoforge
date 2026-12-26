package dev.cubism.neoforge.test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The game test server does not start a world without a test, so this is also what proves that the server boots. */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class SmokeTests {
	@GameTest(template = "empty")
	public static void serverStarts(GameTestHelper helper) {
		helper.succeed();
	}
}

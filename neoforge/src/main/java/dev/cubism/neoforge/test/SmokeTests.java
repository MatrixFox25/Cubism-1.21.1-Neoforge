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

	/** A mixin applies when its target loads. This loads every target, so a method that is not there fails here. */
	@GameTest(template = "empty")
	public static void everyMixinApplies(GameTestHelper helper) {
		org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().audit();
		helper.succeed();
	}
}

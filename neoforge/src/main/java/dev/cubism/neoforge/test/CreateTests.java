package dev.cubism.neoforge.test;

import java.util.Collection;
import java.util.List;
import dev.cubism.platform.Platform;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** The tests of {@link CreateTestCases}, only with Create. Its classes must not load without it. */
@GameTestHolder("cubism")
public final class CreateTests {
	private CreateTests() {}

	@GameTestGenerator
	public static Collection<TestFunction> machines() {
		return Platform.INSTANCE.isModLoaded("create") ? CreateTestCases.all() : List.of();
	}
}

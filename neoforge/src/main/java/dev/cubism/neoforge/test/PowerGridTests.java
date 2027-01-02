package dev.cubism.neoforge.test;

import dev.cubism.platform.Platform;
import java.util.Collection;
import java.util.List;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** The tests of {@link PowerGridTestCases}, only with Create: Power Grid. Its classes must not load without it. */
@GameTestHolder("cubism")
public final class PowerGridTests {
	private PowerGridTests() {}

	@GameTestGenerator
	public static Collection<TestFunction> wires() {
		return Platform.INSTANCE.isModLoaded("powergrid") ? PowerGridTestCases.all() : List.of();
	}
}

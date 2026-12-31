package dev.cubism.neoforge.test;

import java.util.Collection;
import java.util.List;
import dev.cubism.compat.sable.Ships;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.TestFunction;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** The tests of {@link ShipTestCases}, only with Sable. Its classes must not load without it. */
@GameTestHolder("cubism")
public final class ShipTests {
	private ShipTests() {}

	@GameTestGenerator
	public static Collection<TestFunction> ships() {
		return Ships.LOADED ? ShipTestCases.all() : List.of();
	}
}

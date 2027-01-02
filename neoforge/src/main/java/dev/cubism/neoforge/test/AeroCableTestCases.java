package dev.cubism.neoforge.test;

import com.tom.aerocables.AeroCables;
import com.tom.aerocables.common.CommonConnectorBlock;
import com.tom.aerocables.common.CommonRegistration;
import com.tom.aerocables.compat.fe.FECableConnectorBlockEntity;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.simulated_team.simulated.index.SimItems;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.energy.IEnergyStorage;

/** The cables of Aero Cables on a rope between the up and the east face. */
final class AeroCableTestCases {
	private AeroCableTestCases() {}

	static List<TestFunction> all() {
		return List.of(CreateTestCases.test("aeroCableCarriesEnergyOverTheEdge", AeroCableTestCases::cable));
	}

	static ItemStack spool() {
		return new ItemStack(AeroCables.FE_CABLE.item(), 4);
	}

	/** Connectors beside those of the rope. */
	static void ends(Edge e, BlockPos up, BlockPos east) {
		RopeTestCases.ends(e, up, east);
		for (BlockPos pos : List.of(up.south(), east.south())) {
			e.set(pos.below(), CreateTestCases.IRON);
			e.set(pos, CommonRegistration.CONNECTOR.getDefaultState().setValue(CommonConnectorBlock.FACING, Direction.UP));
		}
	}

	static void link(Edge e, BlockPos up, BlockPos east) {
		FakePlayer player = AddonTests.player(e, SimItems.ROPE_COUPLING.asStack());
		RopeTestCases.link(e, player, up, east);
		player.setItemInHand(InteractionHand.MAIN_HAND, spool());
		RopeTestCases.link(e, player, up.south(), east.south());
	}

	static void cables(Edge e) {
		BlockPos up = e.at(-4, RopeTestCases.OVER);
		BlockPos east = e.real(e.at(RopeTestCases.OVER, -4));
		ends(e, up, east);
		link(e, up, east);
	}

	private static IEnergyStorage energy(Edge e, BlockPos pos) {
		return e.level().getCapability(Capabilities.EnergyStorage.BLOCK, pos, Direction.DOWN);
	}

	private static void cable(GameTestHelper helper) {
		AddonTests.onEdge(helper, -30, e -> {
			BlockPos up = e.at(-4, RopeTestCases.OVER);
			BlockPos east = e.real(e.at(RopeTestCases.OVER, -4));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				ends(e, up, east);
				link(e, up, east);
				helper.assertTrue(e.level().getBlockEntity(up.south()) instanceof FECableConnectorBlockEntity
					&& e.level().getBlockEntity(east.south()) instanceof FECableConnectorBlockEntity, "the cable does not hold");
				AddonTests.reload(e, up.south());
				AddonTests.reload(e, east.south());
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(energy(e, up.south()) != null && energy(e, east.south()) != null, "the cable is gone after loading");
					energy(e, up.south()).receiveEnergy(1000, false);
					helper.runAfterDelay(5, () -> {
						helper.assertTrue(energy(e, east.south()).getEnergyStored() > 0, "no energy came over the edge");
						e.level().destroyBlock(east, false);
						helper.runAfterDelay(5, () -> {
							helper.assertTrue(energy(e, up.south()) == null && energy(e, east.south()) == null, "the cable stays without its rope");
							helper.succeed();
						});
					});
				});
			});
		});
	}
}

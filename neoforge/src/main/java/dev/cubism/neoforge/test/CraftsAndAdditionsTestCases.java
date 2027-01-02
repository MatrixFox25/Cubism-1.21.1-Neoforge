package dev.cubism.neoforge.test;

import com.mrh0.createaddition.blocks.connector.base.AbstractConnectorBlock;
import com.mrh0.createaddition.blocks.connector.base.ConnectorMode;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.index.CABlocks;
import com.mrh0.createaddition.index.CAItems;
import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The wires of Crafts & Additions between the up and the east face. */
final class CraftsAndAdditionsTestCases {
	private CraftsAndAdditionsTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("additionsWireCarriesEnergyOverTheEdge", CraftsAndAdditionsTestCases::wireCarriesEnergy),
			CreateTestCases.test("additionsWireHasItsLimitOverTheEdge", CraftsAndAdditionsTestCases::wireHasItsLimit)
		);
	}

	static BlockState connector(Direction attachedTo, ConnectorMode mode) {
		return CABlocks.SMALL_CONNECTOR.getDefaultState().setValue(AbstractConnectorBlock.FACING, attachedTo).setValue(AbstractConnectorBlock.MODE, mode);
	}

	static IWireNode node(Edge e, BlockPos pos) {
		return (IWireNode) e.level().getBlockEntity(pos);
	}

	/** A source on the up face, an accumulator on the east face, and a wire between their connectors. */
	static void wire(Edge e, FakePlayer player, int height) {
		BlockPos up = e.at(-3, height);
		BlockPos east = e.real(e.at(height, -3));
		e.set(up.below(), CABlocks.CREATIVE_ENERGY.getDefaultState());
		e.set(e.real(e.at(height - 1, -3)), CABlocks.MODULAR_ACCUMULATOR.getDefaultState());
		ends(e, up, east);
		AddonTests.click(e, player, up, Direction.UP);
		AddonTests.click(e, player, east, Direction.UP);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, connector(Direction.DOWN, ConnectorMode.Pull));
		e.set(east, connector(e.east(Direction.WEST), ConnectorMode.Push));
	}

	private static void wireCarriesEnergy(GameTestHelper helper) {
		AddonTests.onEdge(helper, -40, e -> {
			FakePlayer player = AddonTests.player(e, CAItems.COPPER_SPOOL.asStack(4));
			wire(e, player, 1);
			BlockPos up = e.at(-3, 1);
			BlockPos east = e.real(e.at(1, -3));
			helper.assertTrue(node(e, up).hasConnectionTo(east) && node(e, east).hasConnectionTo(up), "the connectors have no wire");
			helper.assertTrue(player.getMainHandItem().getCount() == 3, "the wire took " + (4 - player.getMainHandItem().getCount()) + " spools");
			AddonTests.reload(e, up);
			AddonTests.reload(e, east);
			helper.runAfterDelay(60, () -> {
				int stored = e.level().getCapability(Capabilities.EnergyStorage.BLOCK, e.real(e.at(0, -3)), null).getEnergyStored();
				helper.assertTrue(node(e, up).hasConnectionTo(east) && node(e, east).hasConnectionTo(up), "the wire is gone after loading");
				helper.assertTrue(stored > 0, "no energy came over the edge");
				e.level().destroyBlock(east, true);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(!node(e, up).hasAnyConnection(), "the wire stays without its end");
					helper.succeed();
				});
			});
		});
	}

	private static void wireHasItsLimit(GameTestHelper helper) {
		AddonTests.onEdge(helper, -50, e -> {
			BlockPos up = e.at(-13, 1);
			BlockPos east = e.real(e.at(1, -13));
			ends(e, up, east);
			FakePlayer player = AddonTests.player(e, CAItems.COPPER_SPOOL.asStack(4));
			AddonTests.click(e, player, up, Direction.UP);
			AddonTests.click(e, player, east, Direction.UP);
			helper.assertTrue(!node(e, up).hasAnyConnection(), "a wire of 19.8 blocks is longer than the 16 that it can be");
			helper.succeed();
		});
	}
}

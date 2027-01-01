package dev.cubism.neoforge.test;

import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.antarcticgardens.cna.CNABlocks;
import org.antarcticgardens.cna.CNAItems;
import org.antarcticgardens.cna.content.electricity.connector.AbstractElectricalConnector;

/** The wires of Create: New Age between the up and the east face. */
final class NewAgeTestCases {
	private NewAgeTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("newAgeWireCarriesEnergyOverTheEdge", NewAgeTestCases::wireCarriesEnergy),
			CreateTestCases.test("newAgeWireHasItsLimitOverTheEdge", NewAgeTestCases::wireHasItsLimit)
		);
	}

	static BlockState connector(Direction facing) {
		return CNABlocks.ELECTRICAL_CONNECTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing);
	}

	static AbstractElectricalConnector node(Edge e, BlockPos pos) {
		return (AbstractElectricalConnector) e.level().getBlockEntity(pos);
	}

	/** A connector on the up face and one on a motor of the east face, and a wire between them. */
	static void wire(Edge e, FakePlayer player, int height) {
		BlockPos up = e.at(-3, height);
		BlockPos east = e.real(e.at(height, -3));
		e.set(up.below(), CreateTestCases.IRON);
		e.set(e.real(e.at(height - 1, -3)), CNABlocks.BASIC_MOTOR.getDefaultState().setValue(BlockStateProperties.FACING, e.east(Direction.SOUTH)));
		ends(e, up, east);
		AddonTests.click(e, player, up, Direction.UP);
		AddonTests.click(e, player, east, Direction.UP);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, connector(Direction.UP));
		e.set(east, connector(e.east(Direction.EAST)));
	}

	private static void wireCarriesEnergy(GameTestHelper helper) {
		AddonTests.onEdge(helper, -60, e -> {
			BlockPos up = e.at(-3, 1);
			BlockPos east = e.real(e.at(1, -3));
			FakePlayer player = AddonTests.player(e, CNAItems.COPPER_WIRE.asStack(4));
			// A connector makes its network in its first tick.
			wire(e, AddonTests.player(e, ItemStack.EMPTY), 1);
			helper.runAfterDelay(5, () -> {
				AddonTests.click(e, player, up, Direction.UP);
				AddonTests.click(e, player, east, Direction.UP);
				helper.assertTrue(node(e, up).isConnected(east) && node(e, east).isConnected(up), "the connectors have no wire");
				helper.assertTrue(player.getMainHandItem().getCount() == 3, "the wire took " + (4 - player.getMainHandItem().getCount()));
				AddonTests.reload(e, up);
				AddonTests.reload(e, east);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(node(e, up).getNetwork() == node(e, east).getNetwork(), "the connectors are in two networks after loading");
					IEnergyStorage storage = e.level().getCapability(Capabilities.EnergyStorage.BLOCK, up, Direction.DOWN);
					helper.assertTrue(storage.receiveEnergy(100, false) > 0, "the motor over the edge takes no energy");
					e.level().destroyBlock(east, true);
					helper.assertTrue(!node(e, up).isConnected(east), "the wire stays without its end");
					helper.succeed();
				});
			});
		});
	}

	private static void wireHasItsLimit(GameTestHelper helper) {
		AddonTests.onEdge(helper, -70, e -> {
			BlockPos up = e.at(-13, 1);
			BlockPos east = e.real(e.at(1, -13));
			ends(e, up, east);
			helper.runAfterDelay(5, () -> {
				FakePlayer player = AddonTests.player(e, CNAItems.COPPER_WIRE.asStack(4));
				AddonTests.click(e, player, up, Direction.UP);
				AddonTests.click(e, player, east, Direction.UP);
				helper.assertTrue(!node(e, up).isConnected(east), "a wire of 19.8 blocks is longer than the 16 that it can be");
				helper.succeed();
			});
		});
	}
}

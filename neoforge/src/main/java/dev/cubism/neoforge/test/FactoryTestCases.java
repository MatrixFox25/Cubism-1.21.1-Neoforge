package dev.cubism.neoforge.test;

import com.drmangotea.tfmg.content.electricity.connection.cables.CableConnectorBlockEntity;
import com.drmangotea.tfmg.registry.TFMGBlocks;
import com.drmangotea.tfmg.registry.TFMGDataComponents;
import com.drmangotea.tfmg.registry.TFMGItems;
import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The cables of The Factory Must Grow between the up and the east face. */
final class FactoryTestCases {
	private FactoryTestCases() {}

	static List<TestFunction> all() {
		return List.of(CreateTestCases.test("factoryCableCarriesVoltageOverTheEdge", FactoryTestCases::cableCarriesVoltage));
	}

	static BlockState connector(Direction facing) {
		return TFMGBlocks.CABLE_CONNECTOR.getDefaultState().setValue(BlockStateProperties.FACING, facing);
	}

	static CableConnectorBlockEntity node(Edge e, BlockPos pos) {
		return (CableConnectorBlockEntity) e.level().getBlockEntity(pos);
	}

	static ItemStack spool() {
		ItemStack spool = TFMGItems.COPPER_SPOOL.asStack();
		spool.set(TFMGDataComponents.SPOOL_AMOUNT, 1000);
		return spool;
	}

	static void cable(Edge e, FakePlayer player, int height) {
		BlockPos up = e.at(-3, height);
		BlockPos east = e.real(e.at(height, -3));
		e.set(up.below(), TFMGBlocks.CREATIVE_GENERATOR.getDefaultState());
		e.set(e.real(e.at(height - 1, -3)), CreateTestCases.IRON);
		ends(e, up, east);
		AddonTests.click(e, player, up, Direction.UP);
		AddonTests.click(e, player, east, Direction.UP);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, connector(Direction.UP));
		e.set(east, connector(e.east(Direction.EAST)));
	}

	private static void cableCarriesVoltage(GameTestHelper helper) {
		AddonTests.onEdge(helper, -80, e -> {
			BlockPos up = e.at(-3, 1);
			BlockPos east = e.real(e.at(1, -3));
			FakePlayer player = AddonTests.player(e, spool());
			cable(e, player, 1);
			// The two blocks are 4 blocks apart both ways, and a cable takes 125 for 8 blocks.
			int cost = (int) (Math.sqrt(32.0) / 8.0 * 125.0);
			int took = 1000 - player.getMainHandItem().get(TFMGDataComponents.SPOOL_AMOUNT);
			helper.assertTrue(node(e, up).connections.size() == 1 && node(e, east).connections.size() == 1, "the connectors have no cable");
			helper.assertTrue(Math.abs(took - cost) <= 1, "the cable took " + took + ", not " + cost);
			AddonTests.reload(e, up);
			AddonTests.reload(e, east);
			helper.runAfterDelay(40, () -> {
				for (BlockPos pos : new BlockPos[] {up, east}) {
					float length = node(e, pos).connections.getFirst().getLength();
					helper.assertTrue(Math.abs(length - Math.sqrt(32.0)) < 0.1, "the cable is " + length + " long");
				}
				helper.assertTrue(node(e, east).getData().getVoltage() == 500, "the voltage over the edge is " + node(e, east).getData().getVoltage());
				e.level().destroyBlock(east, true);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(node(e, up).connections.isEmpty(), "the cable stays without its end");
					helper.succeed();
				});
			});
		});
	}
}

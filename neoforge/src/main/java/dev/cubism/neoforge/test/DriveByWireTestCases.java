package dev.cubism.neoforge.test;

import dev.cubism.neoforge.test.SeamTests.Edge;
import edn.stratodonut.drivebywire.WireItems;
import edn.stratodonut.drivebywire.wire.WireNetworkManager;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;

/** The links of Drive-By-Wire between the up and the east face. */
final class DriveByWireTestCases {
	private DriveByWireTestCases() {}

	static List<TestFunction> all() {
		return List.of(CreateTestCases.test("driveByWireLinksOverTheEdge", DriveByWireTestCases::link));
	}

	static ItemStack wire() {
		return new ItemStack(WireItems.WIRE.get());
	}

	/** A lever on the up face and a lamp on the east face, linked at the side of the lamp that faces up there. */
	static void link(Edge e, BlockPos lever, BlockPos lamp) {
		e.set(lever.below(), CreateTestCases.IRON);
		ends(e, lever, lamp);
		WireNetworkManager.createConnection(e.level(), lever, lamp, Direction.UP, WireNetworkManager.WORLD_CHANNEL);
	}

	static void ends(Edge e, BlockPos lever, BlockPos lamp) {
		e.set(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR));
		e.set(lamp, Blocks.REDSTONE_LAMP.defaultBlockState());
	}

	private static void link(GameTestHelper helper) {
		AddonTests.onEdge(helper, -120, e -> {
			BlockPos lever = e.at(-3, 1);
			BlockPos lamp = e.real(e.at(1, -3));
			link(e, lever, lamp);
			helper.assertTrue(WireNetworkManager.hasConnection(e.level(), lever, lamp, Direction.UP, WireNetworkManager.WORLD_CHANNEL), "the lever has no link to the lamp");
			pull(e, lever);
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(e.level().getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "the lamp over the edge stays dark");
				pull(e, lever);
				helper.succeedWhen(() -> helper.assertTrue(!e.level().getBlockState(lamp).getValue(RedstoneLampBlock.LIT), "the lamp over the edge stays lit"));
			});
		});
	}

	private static void pull(Edge e, BlockPos lever) {
		((LeverBlock) Blocks.LEVER).pull(e.level().getBlockState(lever), e.level(), lever, null);
	}
}

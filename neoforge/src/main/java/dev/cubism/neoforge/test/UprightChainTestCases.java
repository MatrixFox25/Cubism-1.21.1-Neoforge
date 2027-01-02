package dev.cubism.neoforge.test;

import com.osyris.verticalchainconveyors.VCCChainConveyorMath;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.simibubi.create.content.logistics.box.PackageItem;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The chain conveyors of Vertical Chain Conveyors that do not lie flat, between the up and the east face. */
final class UprightChainTestCases {
	private UprightChainTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("uprightChainGoesOverTheEdge", helper -> chain(helper, -140, Direction.SOUTH, Direction.SOUTH)),
			CreateTestCases.test("chainToAnUprightWheelGoesOverTheEdge", helper -> chain(helper, -150, Direction.DOWN, Direction.SOUTH)),
			CreateTestCases.test("chainFromAnUprightWheelGoesOverTheEdge", helper -> chain(helper, -160, Direction.NORTH, Direction.DOWN))
		);
	}

	static void wheels(Edge e, BlockPos up, BlockPos east, Direction facing, Direction eastFacing, int speed) {
		e.set(up, AllBlocks.CHAIN_CONVEYOR.getDefaultState().setValue(BlockStateProperties.FACING, facing));
		e.set(east, AllBlocks.CHAIN_CONVEYOR.getDefaultState().setValue(BlockStateProperties.FACING, eastFacing));
		CreateTestCases.motor(e, up.relative(facing), facing.getOpposite(), speed);
	}

	private static ChainConveyorBlockEntity conveyor(Edge e, BlockPos pos) {
		return (ChainConveyorBlockEntity) e.level().getBlockEntity(pos);
	}

	/** How a wheel moves at a place of its rim. */
	private static Vec3 rimMotion(ChainConveyorBlockEntity conveyor, Vec3 rim) {
		Direction facing = conveyor.getBlockState().getValue(BlockStateProperties.FACING);
		Vec3 axis = Vec3.atLowerCornerOf(Direction.fromAxisAndDirection(facing.getAxis(), Direction.AxisDirection.POSITIVE).getNormal());
		return axis.cross(rim.subtract(VCCChainConveyorMath.wheelCenter(conveyor.getBlockPos(), facing))).scale(Math.signum(conveyor.getSpeed()));
	}

	private static void chain(GameTestHelper helper, int z, Direction facing, Direction eastFacing) {
		AddonTests.onEdge(helper, z, e -> {
			BlockPos up = e.at(-5, 4);
			BlockPos east = e.real(e.at(4, -6));
			BlockPos connection = east.subtract(up);
			wheels(e, up, east, facing, eastFacing, 64);
			FakePlayer player = AddonTests.player(e, new ItemStack(Items.CHAIN, 64));
			player.setPos(Vec3.atCenterOf(up));
			helper.runAfterDelay(10, () -> {
				new ChainConveyorConnectionPacket(up, east, new ItemStack(Items.CHAIN), true).handle(player);
				helper.assertTrue(conveyor(e, up).connections.contains(connection) && conveyor(e, east).connections.contains(connection.multiply(-1)), "the conveyors are not connected");
				helper.runAfterDelay(40, () -> {
					helper.assertTrue(Math.abs(conveyor(e, east).getSpeed()) == 64.0F, "the wheel over the edge turns at " + conveyor(e, east).getSpeed());
					runs(helper, e, up, east);
					runs(helper, e, east, up);
					ItemStack box = PackageItem.containing(List.of(CreateTestCases.apples(5)));
					conveyor(e, up).addTravellingPackage(new ChainConveyorPackage(0.0F, box), connection);
					arrives(helper, e, up, east, connection);
				});
			});
		});
	}

	/** A chain goes from the rim of one wheel to the rim of the other, the way that both move there. */
	private static void runs(GameTestHelper helper, Edge e, BlockPos from, BlockPos to) {
		ChainConveyorBlockEntity.ConnectionStats stats = conveyor(e, from).connectionStats.get(to.subtract(from));
		int[] m = AcrossEdges.motion(e.level(), from, to);
		Vec3 end = SeamInteraction.move(m, stats.end());
		for (var place : List.of(stats.start(), end)) {
			ChainConveyorBlockEntity conveyor = conveyor(e, place == end ? to : from);
			double off = place.distanceTo(VCCChainConveyorMath.wheelCenter(conveyor.getBlockPos(), conveyor.getBlockState().getValue(BlockStateProperties.FACING)));
			helper.assertTrue(Math.abs(off - 1.25) < 1.0E-3, "the chain from " + from + " is " + off + " from the middle of " + conveyor.getBlockPos());
			Vec3 way = stats.end().subtract(stats.start());
			double along = rimMotion(conveyor, place).dot(place == end ? SeamInteraction.rotate(m, way) : way);
			helper.assertTrue(along > 0.0, "the wheel " + conveyor.getBlockPos() + " moves against the chain from " + from);
		}
		helper.assertTrue(stats.chainLength() > 10.0F && stats.chainLength() < 16.0F, "the chain is " + stats.chainLength() + " long");
	}

	/** The package stays near the chain as it changes to the other wheel. */
	private static void arrives(GameTestHelper helper, Edge e, BlockPos up, BlockPos east, BlockPos connection) {
		Vec3[] arrived = {null};
		helper.succeedWhen(() -> {
			var boxes = conveyor(e, east).getLoopingPackages();
			if (arrived[0] == null && !boxes.isEmpty()) {
				arrived[0] = VCCChainConveyorMath.loopPosition(east, conveyor(e, east).getBlockState().getValue(BlockStateProperties.FACING), boxes.getFirst().chainPosition);
			}
			helper.assertTrue(arrived[0] != null, "the package does not come to the other wheel");
			Vec3 end = SeamInteraction.move(AcrossEdges.motion(e.level(), up, east), conveyor(e, up).connectionStats.get(connection).end());
			helper.assertTrue(arrived[0].distanceTo(end) < 1.0, "the package came to " + arrived[0] + " from the chain that ends at " + end);
		});
	}
}

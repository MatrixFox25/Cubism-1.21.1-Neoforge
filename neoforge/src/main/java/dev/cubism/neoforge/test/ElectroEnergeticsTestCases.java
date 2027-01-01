package dev.cubism.neoforge.test;

import com.george_vi.electroenergetics.CEEBlocks;
import com.george_vi.electroenergetics.CEEItems;
import com.george_vi.electroenergetics.CEEWireTypes;
import com.george_vi.electroenergetics.config.CEEConfigs;
import com.george_vi.electroenergetics.content.connector.ConnectorBlock;
import com.george_vi.electroenergetics.content.creative_battery.CreativeBatteryBlock;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.simulation.infrastructure.InfrastructureSavedData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.electroenergetics.TurnedWires;
import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** The wires of Electro Energetics between the up and the east face. */
final class ElectroEnergeticsTestCases {
	private ElectroEnergeticsTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("electroWireCarriesVoltageOverTheEdge", ElectroEnergeticsTestCases::wireCarriesVoltage),
			CreateTestCases.test("electroWireHurtsOnBothFaces", ElectroEnergeticsTestCases::wireHurts),
			CreateTestCases.test("electroWireHasItsLimitOverTheEdge", ElectroEnergeticsTestCases::wireHasItsLimit)
		);
	}

	/** A battery on the up face with its plus, node 1, and a connector on the east face. */
	static InWorldNodeConnection wire(Edge e, FakePlayer player, int distance, int height) {
		BlockPos up = e.at(-distance, height);
		BlockPos east = e.real(e.at(height, -distance));
		e.set(up.below(), CreateTestCases.IRON);
		e.set(e.real(e.at(height - 1, -distance)), CreateTestCases.IRON);
		e.set(up, CEEBlocks.CREATIVE_BATTERY.getDefaultState().setValue(CreativeBatteryBlock.FACING, Direction.SOUTH));
		e.set(east, CEEBlocks.CONNECTOR.getDefaultState().setValue(ConnectorBlock.FACING, e.east(Direction.EAST)));
		InWorldNode plus = new InWorldNode(1, up);
		InWorldNode end = new InWorldNode(0, east);
		AddonTests.click(e, player, up, Direction.UP, plus.getPosition(e.level()));
		AddonTests.click(e, player, east, Direction.UP, end.getPosition(e.level()));
		return new InWorldNodeConnection(plus, end);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, CEEBlocks.CONNECTOR.getDefaultState().setValue(ConnectorBlock.FACING, Direction.UP));
		e.set(east, CEEBlocks.CONNECTOR.getDefaultState().setValue(ConnectorBlock.FACING, e.east(Direction.EAST)));
	}

	private static void wireCarriesVoltage(GameTestHelper helper) {
		AddonTests.onEdge(helper, -90, e -> {
			InfrastructureSavedData data = InfrastructureSavedData.load(e.level());
			FakePlayer player = AddonTests.player(e, CEEItems.COPPER_WIRE_SPOOL.asStack(4));
			InWorldNodeConnection wire = wire(e, player, 3, 1);
			helper.assertTrue(data.isConnected(wire.node1(), wire.node2()), "the battery and the connector have no wire");
			helper.assertTrue(player.getMainHandItem().getCount() == 3, "the wire took " + (4 - player.getMainHandItem().getCount()) + " spools");
			Vec3 first = wire.node1().getPosition(e.level());
			double length = first.distanceTo(AcrossEdges.shown(e.level(), wire.node2().getPosition(e.level()), first));
			helper.assertTrue(length < 8.0 && Math.abs(data.getConnectionData(wire).length - length) < 0.01, "the wire is " + data.getConnectionData(wire).length + " long, not " + length);
			helper.runAfterDelay(40, () -> {
				double voltage = Math.abs(data.ticker.lastResults.getVoltageAt(new InWorldNode(0, e.real(e.at(1, -3)))));
				helper.assertTrue(Math.abs(voltage - 300.0) < 1.0, "the voltage over the edge is " + voltage);
				e.level().destroyBlock(e.real(e.at(1, -3)), true);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(!data.isConnected(wire.node1(), wire.node2()), "the wire stays without its end");
					helper.assertTrue(data.wireSimulationState.getConnection(wire) == null && !((TurnedWires) data.wireSimulationState).cubism$turned().containsKey(wire), "the wire is still found");
					helper.succeed();
				});
			});
		});
	}

	private static void wireHurts(GameTestHelper helper) {
		AddonTests.onEdge(helper, -100, e -> {
			InfrastructureSavedData data = InfrastructureSavedData.load(e.level());
			InWorldNodeConnection wire = wire(e, AddonTests.player(e, CEEItems.COPPER_WIRE_SPOOL.asStack()), 5, 1);
			BlockPos rod = e.at(-7, 1);
			e.set(rod.below(), CreateTestCases.IRON);
			e.set(rod, CEEBlocks.GROUND_ROD.getDefaultState());
			helper.runAfterDelay(5, () -> data.connect(new InWorldNode(0, e.at(-5, 1)), new InWorldNode(0, rod), CEEWireTypes.COPPER.get()));
			Cow[] cows = {cow(e, wire.node1().getPosition(e.level())), cow(e, wire.node2().getPosition(e.level()))};
			helper.runAfterDelay(60, () -> {
				var turned = ((TurnedWires) data.wireSimulationState).cubism$turned().get(wire);
				helper.assertTrue(turned != null && turned.isOvervolted, "the wire carries nothing on the next face");
				for (Cow cow : cows) {
					helper.assertTrue(cow.getHealth() < cow.getMaxHealth(), "the wire does not hurt at " + cow.position());
					cow.discard();
				}
				helper.succeed();
			});
		});
	}

	private static Cow cow(Edge e, Vec3 pos) {
		Cow cow = new Cow(EntityType.COW, e.level());
		cow.setNoAi(true);
		cow.setNoGravity(true);
		// The current goes through the cow to the ground.
		cow.setOnGround(true);
		// Around the end of the wire, not on top of it.
		cow.setPos(pos.add(0.0, -0.7, 0.0));
		e.level().addFreshEntity(cow);
		return cow;
	}

	private static void wireHasItsLimit(GameTestHelper helper) {
		AddonTests.onEdge(helper, -110, e -> {
			InfrastructureSavedData data = InfrastructureSavedData.load(e.level());
			int far = (int) (CEEConfigs.server().maxBusWireLength.get() / Math.sqrt(2.0)) + 1;
			InWorldNodeConnection wire = wire(e, AddonTests.player(e, CEEItems.IRON_BUS_SPOOL.asStack()), far, 1);
			helper.assertTrue(!data.isConnected(wire.node1(), wire.node2()), "a wire goes further than it can");
			helper.succeed();
		});
	}
}

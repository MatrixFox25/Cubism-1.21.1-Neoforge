package dev.cubism.neoforge.test;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.List;
import net.lpcamors.optical.blocks.COBlocks;
import net.lpcamors.optical.blocks.optical_receptor.OpticalReceptorBlockEntity;
import net.lpcamors.optical.blocks.optical_source.OpticalSourceBlock;
import net.lpcamors.optical.items.COItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.phys.Vec3;

/** The beams of Create: Optical from the up face over the east face. */
final class OpticalTestCases {
	private OpticalTestCases() {}

	static List<TestFunction> all() {
		return List.of(CreateTestCases.test("opticalBeamGoesOverTheEdge", OpticalTestCases::beam));
	}

	/** A source on the up face shines out over the edge, through a sensor onto a receptor that stands high over the east face. */
	static void beam(Edge e, int speed) {
		BlockPos receptor = e.real(e.at(5, 1));
		CreateTestCases.motor(e, e.at(-4, 1), Direction.EAST, speed);
		e.set(e.at(-3, 1), COBlocks.OPTICAL_SOURCE.getDefaultState().setValue(OpticalSourceBlock.HORIZONTAL_FACING, Direction.EAST));
		e.set(e.real(e.at(3, 1)), COBlocks.OPTICAL_SENSOR.getDefaultState());
		e.set(receptor, COBlocks.LIGHT_OPTICAL_RECEPTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.NORTH)
			.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
		((OpticalReceptorBlockEntity) e.level().getBlockEntity(receptor)).addSensor(COItems.OPTICAL_DEVICE.asStack(), e.east(Direction.WEST));
	}

	private static void beam(GameTestHelper helper) {
		AddonTests.onEdge(helper, -130, e -> {
			beam(e, 128);
			BlockPos receptor = e.real(e.at(5, 1));
			helper.runAfterDelay(40, () -> {
				helper.assertTrue(speed(e, receptor) != 0.0F, "the receptor over the edge gets no light");
				Cow cow = new Cow(EntityType.COW, e.level());
				cow.setNoAi(true);
				cow.setNoGravity(true);
				cow.setPos(Vec3.atBottomCenterOf(e.real(e.at(4, 1))));
				e.level().addFreshEntity(cow);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(speed(e, receptor) == 0.0F, "the light goes through a cow");
					cow.discard();
					helper.runAfterDelay(20, () -> {
						helper.assertTrue(speed(e, receptor) != 0.0F, "the light does not come back");
						e.level().destroyBlock(e.at(-3, 1), false);
						helper.succeedWhen(() -> helper.assertTrue(speed(e, receptor) == 0.0F, "the light stays without its source"));
					});
				});
			});
		});
	}

	private static float speed(Edge e, BlockPos receptor) {
		return ((OpticalReceptorBlockEntity) e.level().getBlockEntity(receptor)).getGeneratedSpeed();
	}
}

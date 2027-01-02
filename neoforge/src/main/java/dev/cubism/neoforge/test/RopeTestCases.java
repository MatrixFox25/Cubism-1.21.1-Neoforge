package dev.cubism.neoforge.test;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBlockEntity;
import dev.simulated_team.simulated.content.blocks.rope.strand.client.ZiplineClientManager;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import dev.simulated_team.simulated.index.SimBlocks;
import dev.simulated_team.simulated.index.SimItems;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.joml.Vector3d;

/** The ropes of Aeronautics between the up and the east face. */
final class RopeTestCases {
	/** The connectors stand this far over the corner of the two faces, so that a rope hangs clear of it. */
	static final int OVER = 6;

	private RopeTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("ropeGoesOverTheEdge", RopeTestCases::rope),
			CreateTestCases.test("ropeWinchPullsOverTheEdge", RopeTestCases::winch)
		);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		for (BlockPos pos : List.of(up, east)) {
			e.set(pos.below(), CreateTestCases.IRON);
			e.set(pos, SimBlocks.ROPE_CONNECTOR.getDefaultState().setValue(DirectionalBlock.FACING, Direction.UP));
		}
	}

	static void link(Edge e, FakePlayer player, BlockPos up, BlockPos east) {
		AddonTests.click(e, player, up, Direction.UP);
		AddonTests.click(e, player, east, Direction.UP);
	}

	/** What the client run shows, with a second rope that is long enough to ride on. */
	static void ropes(Edge e) {
		rope(e, e.at(-4, OVER), e.real(e.at(OVER, -4)));
		rope(e, rideStart(e), e.real(e.at(9, -7).north(5)));
	}

	private static BlockPos rideStart(Edge e) {
		return e.at(-6, 13).north(5);
	}

	private static void rope(Edge e, BlockPos up, BlockPos east) {
		ends(e, up, east);
		link(e, AddonTests.player(e, SimItems.ROPE_COUPLING.asStack()), up, east);
	}

	/** The player slides down the rope with a wrench. */
	static void ride(Edge e, ServerPlayer player) {
		ServerRopeStrand rope = holder(e, rideStart(e)).getOwnedStrand();
		Vec3 start = point(rope, 2);
		player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		player.teleportTo(start.x, start.y - 2.3, start.z);
		Minecraft.getInstance().execute(() -> ZiplineClientManager.embark(rope.getUUID()));
	}

	static RopeStrandHolderBehavior holder(Edge e, BlockPos pos) {
		return ((RopeStrandHolderBlockEntity) e.level().getBlockEntity(pos)).getBehavior();
	}

	private static Vec3 point(ServerRopeStrand rope, int i) {
		Vector3d point = rope.getPoints().get(i < 0 ? rope.getPoints().size() + i : i);
		return new Vec3(point.x, point.y, point.z);
	}

	/** The rope hangs from one block to the other, in the frame of the up face. */
	private static void hangs(GameTestHelper helper, Edge e, BlockPos up, BlockPos east, String when) {
		ServerRopeStrand rope = holder(e, up).getOwnedStrand();
		helper.assertTrue(rope != null && rope.isActive() && holder(e, east).isAttached(), when + " there is no rope");
		rope.updatePose();
		Vec3 end = AcrossEdges.shown(e.level(), Vec3.atCenterOf(east), Vec3.atCenterOf(up));
		helper.assertTrue(point(rope, 0).distanceTo(Vec3.atCenterOf(up)) < 0.5 && point(rope, -1).distanceTo(end) < 0.5,
			when + " the rope goes from " + point(rope, 0) + " to " + point(rope, -1) + ", not to " + end);
		for (int i = 1; i < rope.getPoints().size(); i++) {
			helper.assertTrue(point(rope, i).distanceTo(point(rope, i - 1)) < 1.3, when + " the rope is torn at " + point(rope, i));
			helper.assertTrue(Math.max(point(rope, i).x - e.at(1, 0).getX(), point(rope, i).y - e.y() - 1) > 0.0, when + " the rope goes into the cube at " + point(rope, i));
		}
	}

	private static void rope(GameTestHelper helper) {
		AddonTests.onEdge(helper, -336, e -> {
			BlockPos up = e.at(-4, OVER);
			BlockPos east = e.real(e.at(OVER, -4));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				ends(e, up, east);
				FakePlayer player = AddonTests.player(e, SimItems.ROPE_COUPLING.asStack(4));
				link(e, player, up, east);
				helper.assertTrue(player.getMainHandItem().getCount() == 3, "the rope took " + (4 - player.getMainHandItem().getCount()) + " couplings");
				helper.runAfterDelay(40, () -> {
					hangs(helper, e, up, east, "after a while");
					AddonTests.reload(e, up);
					AddonTests.reload(e, east);
					helper.runAfterDelay(20, () -> {
						hangs(helper, e, up, east, "after loading");
						e.level().destroyBlock(east, false);
						helper.runAfterDelay(5, () -> {
							helper.assertTrue(!holder(e, up).isAttached(), "the rope stays without its end");
							helper.succeed();
						});
					});
				});
			});
		});
	}

	private static void winch(GameTestHelper helper) {
		AddonTests.onEdge(helper, -348, e -> {
			BlockPos up = e.at(-4, OVER);
			BlockPos east = e.real(e.at(OVER, -4));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				ends(e, up, east);
				e.set(up, SimBlocks.ROPE_WINCH.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.UP)
					.setValue(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE, true));
				link(e, AddonTests.player(e, SimItems.ROPE_COUPLING.asStack()), east, up);
				helper.runAfterDelay(20, () -> {
					hangs(helper, e, up, east, "with a winch");
					double before = length(e, up);
					CreateTestCases.motor(e, up.west(), Direction.EAST, -32);
					helper.runAfterDelay(30, () -> {
						helper.assertTrue(length(e, up) < before, "the winch pulls nothing in, the rope has " + length(e, up) + " of " + before);
						hangs(helper, e, up, east, "with a winch that pulls");
						helper.succeed();
					});
				});
			});
		});
	}

	private static double length(Edge e, BlockPos up) {
		ServerRopeStrand rope = holder(e, up).getOwnedStrand();
		return rope.getExtension() + rope.getPoints().size() - 2;
	}
}

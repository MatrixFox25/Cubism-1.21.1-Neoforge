package dev.cubism.neoforge.test;

import com.pedrorok.hypertube.blocks.HyperEntranceBlock;
import com.pedrorok.hypertube.blocks.HypertubeBlock;
import com.pedrorok.hypertube.blocks.blockentities.HypertubeBlockEntity;
import com.pedrorok.hypertube.blocks.blockentities.TubePathBlockEntity;
import com.pedrorok.hypertube.core.collision.TubeCollision;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.core.travel.TravelManager;
import com.pedrorok.hypertube.registry.ModBlocks;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import dev.cubism.neoforge.test.SeamTests.Edge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.ArrayList;
import java.util.List;

/** Tubes of Hypertubes that go over an edge, and the ride through them. */
final class HypertubeTestCases {
	private HypertubeTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("hypertubeCurveGoesOverTheEdge", HypertubeTestCases::curve),
			CreateTestCases.test("hypertubeHasItsLimitOverTheEdge", HypertubeTestCases::limit),
			CreateTestCases.test("hypertubeCarriesOverTheEdge", helper -> ride(helper, -190, true)),
			CreateTestCases.test("hypertubeCarriesBackOverTheEdge", helper -> ride(helper, -200, false)),
			CreateTestCases.test("straightHypertubeGoesOverTheEdge", HypertubeTestCases::straight)
		);
	}

	static BlockState tube() {
		return ModBlocks.HYPERTUBE.getDefaultState();
	}

	/** Two tubes and a curve between them, by the clicks of a player. */
	static void curve(Edge e, FakePlayer player, BlockPos up, BlockPos east) {
		e.set(up, tube());
		e.set(east, tube());
		AddonTests.click(e, player, up, Direction.EAST);
		AddonTests.click(e, player, east, e.east(Direction.UP));
	}

	/** A curve with an entrance at each end. */
	static void tunnel(Edge e, int height) {
		curve(e, AddonTests.player(e, ModBlocks.HYPERTUBE.asStack(64)), e.at(-6, height), e.real(e.at(height, -6)));
		e.set(e.at(-7, height), entrance(Direction.EAST));
		e.set(e.real(e.at(height, -7)), entrance(e.east(Direction.UP)));
	}

	/** The thin shape of a tube is easy to miss, so the first end is an entrance. */
	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, entrance(Direction.EAST));
		e.set(east, tube());
	}

	/** Behind the ends that the player of the client joins, so that the solid curve is not in the way. */
	static Edge behind(Edge e) {
		return new Edge(e.level(), e.layout(), e.last(), e.y(), e.z() + 5);
	}

	static void ride(Edge e, ServerPlayer player, int height) {
		BlockPos start = e.at(-7, height);
		player.teleportTo(e.level(), start.getX() + 0.5, start.getY(), start.getZ() + 0.5, -90.0F, 0.0F);
		TravelManager.tryStartTravel(player, e.level().getBlockEntity(start), Direction.EAST, 0.5F);
	}

	private static BlockState entrance(Direction way) {
		return ModBlocks.HYPERTUBE_ENTRANCE.getDefaultState().setValue(HyperEntranceBlock.FACING, way);
	}

	private static HypertubeBlockEntity tube(Edge e, BlockPos pos) {
		return (HypertubeBlockEntity) e.level().getBlockEntity(pos);
	}

	private static void curve(GameTestHelper helper) {
		AddonTests.onEdge(helper, -170, e -> {
			BlockPos up = e.at(-6, 3);
			BlockPos east = e.real(e.at(3, -6));
			FakePlayer player = AddonTests.player(e, ModBlocks.HYPERTUBE.asStack(64));
			curve(e, player, up, east);
			helper.assertTrue(tube(e, up).getConnectionOne() instanceof BezierConnection, "the first tube has no curve");
			helper.assertTrue(tube(e, east).getConnectionOne() instanceof SimpleConnection back && back.pos().equals(up), "the tube over the edge does not know the first");
			helper.assertTrue(player.getMainHandItem().getCount() == 52, "the curve took " + (64 - player.getMainHandItem().getCount()) + " tubes, not 12");
			helper.assertTrue(e.level().getBlockState(east).getValue(HypertubeBlock.CONNECTED), "the tube over the edge is not joined");
			AddonTests.reload(e, up);
			AddonTests.reload(e, east);
			BezierConnection curve = (BezierConnection) tube(e, up).getConnectionOne();
			List<Vec3> points = curve.getBezierPoints(e.level(), up);
			helper.assertTrue(points.getLast().distanceTo(Vec3.atCenterOf(e.at(3, -6))) < 1.0E-3, "the curve ends at " + points.getLast());
			helper.assertTrue(points.get(1).y < points.get(0).y + 1.0E-3 && points.get(1).x > points.get(0).x, "the curve does not leave along the first tube");
			helper.assertTrue(tube(e, east).getConnectionInDirection(e.east(Direction.UP)) != null, "the curve does not come to the side that was clicked");

			List<BlockPos> solid = EdgeTubes.owners(e.level(), TubeCollision.occupiedVolume(points));
			int beyond = 0;
			for (BlockPos pos : solid) {
				helper.assertTrue(e.level().getBlockEntity(pos) instanceof TubePathBlockEntity, "the curve is not solid at " + pos);
				AABB box = ((TubePathBlockEntity) e.level().getBlockEntity(pos)).shape().bounds().move(pos);
				Vec3 middle = AcrossEdges.shown(e.level(), box.getCenter(), Vec3.atCenterOf(up));
				double off = points.stream().mapToDouble(middle::distanceTo).min().orElseThrow();
				helper.assertTrue(off < 1.3, "the curve is solid " + off + " beside it at " + pos);
				beyond += AcrossEdges.motion(e.level(), up, pos) == null ? 0 : 1;
			}
			helper.assertTrue(beyond > 3 && solid.size() - beyond > 3, beyond + " of " + solid.size() + " blocks of the curve are over the edge");

			player.gameMode.destroyBlock(east);
			helper.assertTrue(tube(e, up).getConnectionOne() == null, "the curve stays without its end");
			helper.assertTrue(solid.stream().allMatch(pos -> e.level().getBlockState(pos).isAir()), "the curve stays solid without its end");
			helper.succeed();
		});
	}

	private static void limit(GameTestHelper helper) {
		AddonTests.onEdge(helper, -180, e -> {
			BlockPos up = e.at(-30, 3);
			FakePlayer player = AddonTests.player(e, ModBlocks.HYPERTUBE.asStack(64));
			curve(e, player, up, e.real(e.at(3, -30)));
			helper.assertTrue(!tube(e, up).isConnected(), "a tube of 46 blocks is longer than the 40 that it can be");
			helper.succeed();
		});
	}

	/** A cow goes through a curve and comes out on the other face. */
	private static void ride(GameTestHelper helper, int z, boolean east) {
		AddonTests.onEdge(helper, z, e -> SeamTests.whenTicking(helper, List.of(e.at(-10, 3), e.real(e.at(3, -10))), () -> {
			tunnel(e, 3);
			List<Vec3> path = new ArrayList<>(((BezierConnection) tube(e, e.at(-6, 3)).getConnectionOne()).getBezierPoints(e.level(), e.at(-6, 3)));
			for (int i = 0; i < 4; i++) {
				path.addFirst(Vec3.atCenterOf(e.at(-7 - i, 3)));
				path.add(Vec3.atCenterOf(e.at(3, -7 - i)));
			}
			travel(helper, e, east ? e.at(-7, 3) : e.real(e.at(3, -7)), east ? Direction.EAST : e.east(Direction.UP), path, east ? e.at(3, -8) : e.at(-8, 3), east ? Direction.DOWN : Direction.WEST);
		}));
	}

	/** Tubes in a row, which join by themselves. Over the edge the row stands upright. */
	private static void straight(GameTestHelper helper) {
		AddonTests.onEdge(helper, -210, e -> {
			List<Vec3> path = new ArrayList<>();
			for (int i = -4; i <= 8; i++) {
				path.add(Vec3.atCenterOf(e.at(i, 2)));
			}
			for (int i = -2; i <= 5; i++) {
				e.set(e.real(e.at(i, 2)), tube());
			}
			e.set(e.at(-3, 2), entrance(Direction.EAST));
			e.set(e.real(e.at(6, 2)), entrance(e.east(Direction.WEST)));
			helper.runAfterDelay(5, () -> {
				for (int i = -2; i <= 5; i++) {
					BlockState state = e.level().getBlockState(e.real(e.at(i, 2)));
					helper.assertTrue(state.getValue(HypertubeBlock.CONNECTED) && state.getValue(i > 2 ? HypertubeBlock.UP_DOWN : HypertubeBlock.EAST_WEST), "the tube " + i + " of the row is " + state);
				}
				travel(helper, e, e.at(-3, 2), Direction.EAST, path, e.at(7, 2), Direction.EAST);
			});
		});
	}

	/** @param path the middle of the tube, {@code end} where the cow comes out and {@code out} its way there, all as the up face shows them */
	private static void travel(GameTestHelper helper, Edge e, BlockPos entrance, Direction way, List<Vec3> path, BlockPos end, Direction out) {
		LivingEntity cow = EntityType.COW.create(e.level());
		cow.setPos(Vec3.atBottomCenterOf(entrance));
		e.level().addFreshEntity(cow);
		Vec3 near = Vec3.atCenterOf(e.at(-6, 3));
		boolean[] started = {false};
		helper.succeedWhen(() -> {
			if (!started[0]) {
				helper.assertTrue(TravelManager.tryStartTravel(cow, e.level().getBlockEntity(entrance), way, 0.6F), "the cow does not start");
				started[0] = true;
			}
			Vec3 middle = AcrossEdges.shown(e.level(), cow.position().add(0.0, 0.25, 0.0), near);
			double off = Double.MAX_VALUE;
			for (int i = 1; i < path.size(); i++) {
				Vec3 from = path.get(i - 1);
				Vec3 step = path.get(i).subtract(from);
				double part = Math.clamp(middle.subtract(from).dot(step) / step.lengthSqr(), 0.0, 1.0);
				off = Math.min(off, middle.distanceTo(from.add(step.scale(part))));
			}
			if (off > 1.0) {
				helper.fail("the cow is " + off + " beside the tube at " + middle);
			}
			helper.assertTrue(!TravelManager.hasHyperTubeData(cow), "the cow is still on its way at " + middle);
			helper.assertTrue(middle.distanceTo(Vec3.atCenterOf(end)) < 2.5, "the cow came out at " + middle + ", not at " + end);
			helper.assertTrue(e.layout().faceIndexAt(cow.getBlockX()) == e.layout().faceIndexAt(AcrossEdges.stored(e.level(), end).getX()), "the cow is not on the face where it came out");
			Vec3 motion = EdgeTubes.turn(e.level(), cow.position(), near, cow.getDeltaMovement());
			helper.assertTrue(motion.dot(Vec3.atLowerCornerOf(out.getNormal())) > 0.3, "the cow comes out with " + motion);
			cow.discard();
		});
	}
}

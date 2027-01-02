package dev.cubism.neoforge.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.compat.sable.ShipSeams;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.JOMLConversion;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.sublevel.storage.SubLevelRemovalReason;
import dev.ryanhcode.sable.sublevel.system.SubLevelPhysicsSystem;
import dev.silvergold.simulatedcoasters.SimulatedCoastersBlocks;
import dev.silvergold.simulatedcoasters.track.CoasterTrackPlacementCommitDeferral;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import dev.silvergold.simulatedcoasters.track.cart.CoasterCartMidTrackPlacement;
import dev.silvergold.simulatedcoasters.track.cart.CoasterCartSpawner;
import dev.silvergold.simulatedcoasters.track.cart.CoasterCartTrainLinkConstraint;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraph;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraphManager;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathTrackFrame;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.joml.Quaterniond;
import org.joml.Vector3d;

/** The tracks and carts of Coasters Simulated. */
final class CoasterTestCases {
	/** The anchors stand this far over the corner of the two faces. */
	private static final int OVER = 5;

	private CoasterTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("coasterTrackGoesOverTheEdge", helper -> track(helper, -300)),
			CreateTestCases.test("coasterCartGoesOverTheEdge", helper -> cart(helper, -312)),
			CreateTestCases.test("coasterTrainGoesOverTheEdge", helper -> train(helper, -324))
		);
	}

	/** Two anchors on each face. */
	record Coaster(Edge e, BlockPos far, BlockPos up, BlockPos east, BlockPos down) {
		static Coaster of(Edge e) {
			return new Coaster(e, e.at(-16, OVER), e.at(-5, OVER), e.real(e.at(OVER - 1, -6)), e.real(e.at(OVER - 1, -17)));
		}

		List<BlockPos> all() {
			return List.of(this.far, this.up, this.east, this.down);
		}

		void place() {
			this.all().forEach(pos -> this.e.set(pos, SimulatedCoastersBlocks.COASTER_ANCHORPOINT.get().defaultBlockState()));
		}

		/** Lays one track as a player does. The next one goes on from it when it is there, at the end of the tick. */
		void link(FakePlayer player, int i) {
			AddonTests.click(this.e, player, this.all().get(i), Direction.UP);
			AddonTests.click(this.e, player, this.all().get(i + 1), Direction.UP);
		}

		CoasterAnchorpointBlockEntity anchor(BlockPos pos) {
			return (CoasterAnchorpointBlockEntity) this.e.level().getBlockEntity(pos);
		}

		CoasterPathGraph graph() {
			return CoasterPathGraphManager.get(this.e.level());
		}

		/** The tracks of this coaster in the graph, in the frame of the face of {@code near}. */
		long tracks(BlockPos near) {
			List<BlockPos> shown = this.all().stream().map(pos -> AcrossEdges.shown(this.e.level(), pos, near)).toList();
			return this.graph().edges().stream().filter(edge -> shown.contains(edge.from()) && shown.contains(edge.to())).count();
		}

		ServerSubLevel cart(Vec3 near) {
			CoasterPathTrackFrame.GraphHit hit = CoasterPathTrackFrame.nearestGraphHit(this.e.level(), this.graph(), near, 9.0);
			Quaterniond turn = CoasterPathTrackFrame.quaternionFromTrackBasis(CoasterPathTrackFrame.trackBasisAtHit(this.e.level(), hit));
			return CoasterCartSpawner.spawnMinimalContraption(this.e.level(), CoasterCartMidTrackPlacement.plotOriginForGraphHit(this.e.level(), hit, turn, null), turn, hit);
		}
	}

	/** The coaster that the client run shows, with a cart that stands on it. */
	static void blocks(Edge e) {
		Coaster coaster = Coaster.of(e);
		coaster.place();
		FakePlayer player = AddonTests.player(e, trackItem());
		for (int i = 0; i < 3; i++) {
			coaster.link(player, i);
			CoasterTrackPlacementCommitDeferral.flushPending(e.level().getServer());
		}
	}

	static void links(Edge e) {
		Coaster coaster = Coaster.of(e);
		coaster.cart(Vec3.atCenterOf(coaster.up()).add(2.0, 0.5, 0.0));
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		e.set(up, SimulatedCoastersBlocks.COASTER_ANCHORPOINT.get().defaultBlockState());
		e.set(east, SimulatedCoastersBlocks.COASTER_ANCHORPOINT.get().defaultBlockState());
	}

	/** The player sits in a cart of its own that gets a push. */
	static void ride(Edge e, ServerPlayer player) {
		player.stopRiding();
		SubLevelContainer carts = SubLevelContainer.getContainer(e.level());
		List.copyOf(carts.getAllSubLevels()).forEach(cart -> carts.removeSubLevel(cart, SubLevelRemovalReason.REMOVED));
		Coaster coaster = Coaster.of(e);
		ServerSubLevel cart = coaster.cart(Vec3.atCenterOf(coaster.far()).add(3.0, 0.5, 0.0));
		BlockPos seat = cart.getPlot().getCenterBlock().above();
		e.level().setBlock(seat, AllBlocks.SEATS.get(DyeColor.RED).getDefaultState(), 3);
		SeatBlock.sitDown(e.level(), seat, player);
		SubLevelPhysicsSystem.require(e.level()).getPipeline().addLinearAndAngularVelocity(cart, new Vector3d(10.0, 0.0, 0.0), JOMLConversion.ZERO);
	}

	static ItemStack trackItem() {
		return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("simulatedcoasters:coaster_track")), 64);
	}

	private static void onEdge(GameTestHelper helper, int z, Consumer<Coaster> test) {
		AddonTests.onEdge(helper, z, e -> {
			Coaster coaster = Coaster.of(e);
			List<BlockPos> used = new ArrayList<>();
			for (int i = -20; i <= OVER + 4; i += 4) {
				for (int k : new int[] {-4, 4}) {
					used.add(e.at(i, OVER).south(k));
					used.add(e.real(e.at(OVER, i).south(k)));
				}
			}
			SeamTests.whenTicking(helper, used, () -> {
				coaster.place();
				FakePlayer player = AddonTests.player(e, trackItem());
				for (int i = 0; i < 3; i++) {
					int track = i;
					helper.runAfterDelay(2 + 2 * i, () -> coaster.link(player, track));
				}
				helper.runAfterDelay(12, () -> {
					helper.assertTrue(coaster.tracks(coaster.up()) == 3, "the carts find " + coaster.tracks(coaster.up()) + " tracks on the up face");
					helper.assertTrue(coaster.tracks(coaster.east()) == 3, "the carts find " + coaster.tracks(coaster.east()) + " tracks on the east face");
					test.accept(coaster);
				});
			});
		});
	}

	private static BezierConnection over(Coaster c, BlockPos from, BlockPos to) {
		return c.anchor(from).getAnchorPeerCurvesView().get(AcrossEdges.shown(c.e().level(), to, from));
	}

	private static void track(GameTestHelper helper, int z) {
		onEdge(helper, z, c -> {
			Edge e = c.e();
			BezierConnection there = over(c, c.up(), c.east());
			BezierConnection back = over(c, c.east(), c.up());
			helper.assertTrue(there != null && back != null, "the anchors do not know the track over the edge");
			helper.assertTrue(there.isPrimary() != back.isPrimary(), "the track would show twice");
			for (int i = 0; i <= 20; i++) {
				Vec3 point = there.getPosition(i / 20.0);
				Vec3 other = AcrossEdges.shown(e.level(), back.getPosition(1.0 - i / 20.0), point);
				helper.assertTrue(other.distanceTo(point) < 1.0E-2, "the two ends have the track at " + point + " and at " + other);
				double over = Math.max(point.x - e.at(1, 0).getX(), point.y - e.y() - 1);
				helper.assertTrue(over > 0.0, "the track goes into the cube, at " + point);
			}
			AddonTests.reload(e, c.up());
			AddonTests.reload(e, c.east());
			helper.runAfterDelay(5, () -> {
				helper.assertTrue(over(c, c.up(), c.east()) != null && over(c, c.east(), c.up()) != null, "the track is gone after loading");
				FakePlayer player = AddonTests.player(e, ItemStack.EMPTY);
				player.gameMode.destroyBlock(c.east());
				helper.runAfterDelay(5, () -> {
					helper.assertTrue(c.anchor(c.up()).legCount() == 1 && c.anchor(c.down()).legCount() == 0, "a track still goes to the anchor that is gone");
					helper.assertTrue(c.tracks(c.up()) == 1 && c.tracks(c.east()) == 1,
						"the carts still find " + c.tracks(c.up()) + " and " + c.tracks(c.east()) + " tracks");
					helper.succeed();
				});
			});
		});
	}

	private static void cart(GameTestHelper helper, int z) {
		onEdge(helper, z, c -> roll(helper, c, List.of(c.cart(Vec3.atCenterOf(c.far()).add(2.0, 0.5, 0.0)))));
	}

	private static void train(GameTestHelper helper, int z) {
		onEdge(helper, z, c -> {
			List<ServerSubLevel> carts = new ArrayList<>();
			for (int i = 0; i < 3; i++) {
				carts.add(c.cart(Vec3.atCenterOf(c.far()).add(7.0 - 2.5 * i, 0.5, 0.0)));
			}
			helper.runAfterDelay(5, () -> {
				for (int i = 1; i < 3; i++) {
					helper.assertTrue(CoasterCartTrainLinkConstraint.linkCarts(c.e().level(), carts.get(i - 1), carts.get(i)), "the carts do not link");
				}
				roll(helper, c, carts);
			});
		});
	}

	/** Pushes the carts along the track once, and follows them to the last anchor. */
	private static void roll(GameTestHelper helper, Coaster c, List<ServerSubLevel> carts) {
		helper.runAfterDelay(5, () -> {
			for (ServerSubLevel cart : carts) {
				SubLevelPhysicsSystem.require(c.e().level()).getPipeline().addLinearAndAngularVelocity(cart, new Vector3d(8.0, 0.0, 0.0), JOMLConversion.ZERO);
			}
			follow(helper, c, carts, 0);
		});
	}

	private static void follow(GameTestHelper helper, Coaster c, List<ServerSubLevel> carts, int ticks) {
		Edge e = c.e();
		helper.runAfterDelay(1, () -> {
			boolean there = true;
			for (ServerSubLevel cart : carts) {
				helper.assertFalse(cart.isRemoved(), "a cart is gone after " + ticks + " ticks");
				Vec3 pos = JOMLConversion.toMojang(cart.logicalPose().position());
				CoasterPathTrackFrame.GraphHit hit = CoasterPathTrackFrame.nearestGraphHit(e.level(), c.graph(), pos, 4.0);
				helper.assertTrue(hit != null && hit.point().distanceTo(pos) < 0.6, "after " + ticks + " ticks a cart is at " + pos + ", off its track " + (hit == null ? null : hit.point() + " " + hit.t() + " " + hit.edge().from() + hit.edge().to()));
				Vec3 up = cart.logicalPose().transformNormal(new Vec3(0.0, 1.0, 0.0));
				helper.assertTrue(up.dot(CoasterPathTrackFrame.trackBasisAtHit(e.level(), hit).up()) > 0.95, "a cart leans on its track, its top is to " + up);
				helper.assertTrue(CoasterCartTrainLinkConstraint.getTrainLinkedCartIds(cart).size() >= carts.size(), "the train is apart");
				Vec3 shown = AcrossEdges.shown(e.level(), pos, Vec3.atCenterOf(c.far()));
				there &= shown.y < e.at(0, -4).getY();
			}
			// All carts of a train are in one region.
			helper.assertTrue(carts.stream().map(cart -> ShipSeams.region(e.layout(), cart.logicalPose().position())).distinct().count() == 1, "the train is on two faces");
			if (there) {
				helper.assertTrue(ShipSeams.region(e.layout(), carts.getFirst().logicalPose().position())
					== SeamInteraction.regionFace(e.layout(), c.east().getX(), c.east().getZ()), "the carts are still on the up face");
				carts.forEach(cart -> SubLevelContainer.getContainer(e.level()).removeSubLevel(cart, SubLevelRemovalReason.REMOVED));
				helper.succeed();
			} else {
				follow(helper, c, carts, ticks + 1);
			}
		});
	}
}

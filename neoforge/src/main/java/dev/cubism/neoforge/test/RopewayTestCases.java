package dev.cubism.neoforge.test;

import com.simibubi.create.content.contraptions.actors.seat.SeatBlock;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import net.liukrast.ropeways.registry.RopewaysBlocks;
import net.liukrast.ropeways.registry.RopewaysItems;
import net.liukrast.ropeways.world.entity.RopewayContraptionEntity;
import net.liukrast.ropeways.world.level.block.BullwheelBlock;
import net.liukrast.ropeways.world.level.block.CableObserverBlock;
import net.liukrast.ropeways.world.level.block.SheaveBlock;
import net.liukrast.ropeways.world.level.block.state.properties.SheaveFacing;
import net.liukrast.ropeways.world.level.ropeway.RopeCircuit;
import net.liukrast.ropeways.world.level.ropeway.RopewaySavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** The cable cars of Ropeways. */
final class RopewayTestCases {
	/** The rope lies this far over the corner of the two faces. */
	private static final int OVER = 5;
	/** The two halves of the rope go past a bullwheel on both sides. */
	private static final int WIDE = 2;

	private RopewayTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("ropeGoesOverTheEdge", helper -> rope(helper, -264)),
			CreateTestCases.test("cabinGoesOverTheEdgeAndBack", helper -> cabin(helper, -276)),
			CreateTestCases.test("observerSeesACabinOverTheEdge", helper -> observer(helper, -288))
		);
	}

	/** Two bullwheels that lie flat on their faces, and a sheave for each way at the edge. */
	record Ropeway(Edge e, BlockPos up, BlockPos east, BlockPos there, BlockPos back) {
		static Ropeway of(Edge e, int length) {
			BlockPos corner = e.at(OVER - 1, OVER);
			return new Ropeway(e, e.at(-length, OVER), e.real(e.at(OVER - 1, -length)), corner.south(WIDE), corner.north(WIDE));
		}

		void place(int speed) {
			BlockState wheel = RopewaysBlocks.BULLWHEELS.get(DyeColor.WHITE).get().defaultBlockState().setValue(BullwheelBlock.AXIS, Direction.Axis.Y);
			this.e.set(this.up, wheel);
			this.e.set(this.east, wheel);
			BlockState sheave = RopewaysBlocks.SHEAVE.get().defaultBlockState().setValue(SheaveBlock.FACING, SheaveFacing.SOUTH);
			this.e.set(this.there, sheave);
			this.e.set(this.back, sheave);
			CreateTestCases.motor(this.e, this.up.below(), Direction.UP, speed);
		}

		/** Hangs the rope as a player does. */
		void link(FakePlayer player) {
			BlockPos[] way = {this.up, this.there, this.east, this.back, this.up};
			for (int i = 1; i < way.length; i++) {
				AddonTests.click(this.e, player, way[i - 1], Direction.UP);
				AddonTests.click(this.e, player, way[i], Direction.UP);
			}
		}

		RopeCircuit circuit() {
			return RopewaySavedData.get(this.e.level()).circuitAt(this.up);
		}

		/** A grip at the rope on the up face, with a seat under it, and maybe someone on that. A click makes it a cabin. */
		void cabin(FakePlayer player, @Nullable Entity rider) {
			BlockPos grip = this.up.offset(4, 0, WIDE);
			this.e.set(grip, RopewaysBlocks.CABLE_GRIPS.get(DyeColor.WHITE).get().defaultBlockState());
			this.e.set(grip.below(), CreateTestCases.IRON);
			this.e.set(grip.below(2), RopewaysBlocks.IRON_SEATS.get(DyeColor.WHITE).get().defaultBlockState());
			if (rider != null) {
				SeatBlock.sitDown(this.e.level(), grip.below(2), rider);
			}
			this.e.level().addFreshEntity(new SuperGlueEntity(this.e.level(), SuperGlueEntity.span(grip, grip.below(2))));
			player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
			player.setShiftKeyDown(true);
			AddonTests.click(this.e, player, grip, Direction.UP);
		}
	}

	/** The loop that the client run shows. */
	static void blocks(Edge e) {
		Ropeway.of(e, 8).place(32);
	}

	static void links(Edge e) {
		FakePlayer player = AddonTests.player(e, cable());
		Ropeway ropeway = Ropeway.of(e, 8);
		ropeway.link(player);
		ropeway.cabin(player, null);
	}

	static void ends(Edge e, BlockPos up, BlockPos east) {
		BlockState sheave = RopewaysBlocks.SHEAVE.get().defaultBlockState().setValue(SheaveBlock.FACING, SheaveFacing.SOUTH);
		e.set(up, sheave);
		e.set(east, sheave);
	}

	/** The player goes in a cabin of its own. */
	static void ride(Edge e, ServerPlayer player) {
		Ropeway ropeway = Ropeway.of(e, 8);
		player.stopRiding();
		for (Entity cabin : e.level().getEntities(EntityTypeTest.forClass(RopewayContraptionEntity.class), cabin -> true)) {
			cabin.discard();
		}
		ropeway.cabin(AddonTests.player(e, ItemStack.EMPTY), player);
	}

	static ItemStack cable() {
		return new ItemStack(RopewaysItems.CABLE.get(), 64);
	}

	private static void onEdge(GameTestHelper helper, int z, int length, int speed, Consumer<Ropeway> test) {
		AddonTests.onEdge(helper, z, e -> {
			Ropeway ropeway = Ropeway.of(e, length);
			List<BlockPos> used = new ArrayList<>();
			for (int i = -length - WIDE - 2; i <= OVER + 4; i += 4) {
				for (int k : new int[] {-4, 4}) {
					used.add(e.at(i, OVER).south(k));
					used.add(e.real(e.at(OVER, i).south(k)));
				}
			}
			SeamTests.whenTicking(helper, used, () -> {
				ropeway.place(speed);
				helper.runAfterDelay(10, () -> test.accept(ropeway));
			});
		});
	}

	private static void rope(GameTestHelper helper, int z) {
		onEdge(helper, z, 10, 32, r -> {
			FakePlayer player = AddonTests.player(r.e(), cable());
			r.link(player);
			RopeCircuit circuit = r.circuit();
			helper.assertTrue(circuit != null && circuit.contains(r.east()), "the rope is no loop over the edge");
			int used = 64 - player.getMainHandItem().getCount();
			double length = circuit.path().length();
			// Twice from wheel to corner and on to the other wheel, and half around both wheels.
			double expected = 4 * (10 + OVER - 1) + 2 * Math.PI * WIDE;
			helper.assertTrue(Math.abs(length - expected) < 4.0, "the rope is " + length + " long, not " + expected);
			helper.assertTrue(used > 0 && used < 64, "the rope cost " + used);
			for (int s = 0; s < circuit.path().cycle() * 4; s++) {
				Vec3 point = circuit.path().point(s / 4.0);
				double over = Math.max(point.x - r.e().at(OVER - 1, 0).getX(), point.y - r.e().at(0, OVER).getY());
				helper.assertTrue(over > 0.1, "the rope goes inside of the sheaves, at " + point);
			}
			helper.runAfterDelay(40, () -> {
				float speed = CreateTestCases.speed(r.e(), r.east());
				helper.assertTrue(Math.abs(speed) > 30.0F, "the rope turns the other bullwheel at " + speed);
				AddonTests.reload(r.e(), r.up());
				AddonTests.reload(r.e(), r.east());
				helper.runAfterDelay(45, () -> {
					helper.assertTrue(r.circuit() != null && r.circuit().contains(r.east()), "the rope is gone after loading");
					helper.assertTrue(CreateTestCases.speed(r.e(), r.east()) == speed, "the other bullwheel turns at " + CreateTestCases.speed(r.e(), r.east()));
					player.gameMode.destroyBlock(r.there());
					helper.assertTrue(r.circuit() == null, "the rope is still a loop without its sheave");
					helper.succeed();
				});
			});
		});
	}

	private static RopewayContraptionEntity only(GameTestHelper helper, Ropeway r) {
		List<RopewayContraptionEntity> cabins = r.e().level().getEntitiesOfClass(RopewayContraptionEntity.class, new AABB(r.up()).inflate(12.0, 12.0, 5.0));
		helper.assertTrue(cabins.size() == 1, "there are " + cabins.size() + " cabins");
		return cabins.getFirst();
	}

	private static void cabin(GameTestHelper helper, int z) {
		onEdge(helper, z, 10, 128, r -> {
			FakePlayer player = AddonTests.player(r.e(), cable());
			r.link(player);
			Pig pig = EntityType.PIG.create(r.e().level());
			pig.moveTo(Vec3.atCenterOf(r.up()));
			r.e().level().addFreshEntity(pig);
			r.cabin(player, pig);
			helper.runAfterDelay(5, () -> {
				RopewayContraptionEntity cabin = only(helper, r);
				watch(helper, r, cabin, pig, cabin.position(), new HashSet<>(), 0);
			});
		});
	}

	/** Follows the cabin each tick until it has been on both faces and is on the first one again. */
	private static void watch(GameTestHelper helper, Ropeway r, RopewayContraptionEntity cabin, Pig pig, Vec3 last, Set<Integer> faces, int ticks) {
		Edge e = r.e();
		helper.runAfterDelay(1, () -> {
			helper.assertTrue(cabin.isAlive() && pig.getVehicle() == cabin, "the cabin or its rider is gone after " + ticks + " ticks, last at " + last);
			Vec3 grip = cabin.getClampPosition(cabin.getRopeAttachments().getFirst());
			BlockPos block = BlockPos.containing(grip);
			helper.assertTrue(e.real(block).equals(block), "the cabin hangs at " + grip + ", which belongs to the next face");
			helper.assertTrue(Math.abs(pig.getY() - (grip.y - 2.0)) < 1.0 && pig.distanceTo(cabin) < 4.0F, "the rider is at " + pig.position() + " under " + grip);
			Vec3 near = AcrossEdges.shown(e.level(), last, grip);
			helper.assertTrue(near.distanceTo(grip) < 2.5 || ticks == 0, "the cabin jumps from " + last + " to " + grip);
			int face = SeamInteraction.regionFace(e.layout(), grip.x, grip.z);
			// It was built on the first way. It turns around at the other bullwheel, and then it goes back with its front ahead.
			if (!last.equals(near)) {
				Direction on = face == e.layout().faceIndexAt(r.up().getX()) ? Direction.WEST : e.east(Direction.DOWN);
				double yaw = Math.toRadians(cabin.getInitialHeading() + cabin.getViewYaw(1.0F));
				helper.assertTrue(on.getStepX() * Math.cos(yaw) - on.getStepZ() * Math.sin(yaw) > 0.99, "the cabin comes over the edge with its front to " + Math.toDegrees(yaw) + ", not " + on);
			}
			boolean round = faces.size() == 2 && face == e.layout().faceIndexAt(r.up().getX());
			faces.add(face);
			if (round) {
				helper.succeed();
			} else {
				watch(helper, r, cabin, pig, grip, faces, ticks + 1);
			}
		});
	}

	private static void observer(GameTestHelper helper, int z) {
		onEdge(helper, z, 10, 128, r -> {
			Edge e = r.e();
			FakePlayer player = AddonTests.player(e, cable());
			r.link(player);
			r.cabin(player, null);
			BlockPos observer = e.real(e.at(OVER, -2).south(WIDE));
			Direction.Axis way = e.east(Direction.DOWN).getAxis();
			e.set(observer, RopewaysBlocks.CABLE_OBSERVER.get().defaultBlockState().setValue(CableObserverBlock.AXIS, way));
			helper.succeedWhen(() -> {
				BlockState state = e.level().getBlockState(observer);
				helper.assertTrue(state.getValue(CableObserverBlock.ACTIVE), "the observer does not find the rope");
				helper.assertTrue(state.getValue(CableObserverBlock.POWERED), "the observer does not see the cabin");
			});
		});
	}
}

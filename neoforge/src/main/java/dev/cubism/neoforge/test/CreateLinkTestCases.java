package dev.cubism.neoforge.test;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltSlicer;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.funnel.BeltFunnelBlock;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import java.util.Collection;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

/** What a player of Create places between two blocks, with one of them past the edge: belts, chains and linked blocks. */
public final class CreateLinkTestCases {
	private CreateLinkTestCases() {}

	static Collection<TestFunction> all() {
		return List.of(
			CreateTestCases.test("beltBendsOverTheEdge", helper -> beltOverTheEdge(helper, 280, 64)),
			CreateTestCases.test("beltRunsBackOverTheEdge", helper -> beltOverTheEdge(helper, 290, -64)),
			CreateTestCases.test("beltFitsEveryEdge", CreateLinkTestCases::beltFitsEveryEdge),
			CreateTestCases.test("beltGrowsOverTheEdge", CreateLinkTestCases::beltGrowsOverTheEdge),
			CreateTestCases.test("beltServesMachinesOverTheEdge", CreateLinkTestCases::beltServesMachinesOverTheEdge),
			CreateTestCases.test("beltCarriesMobsOverTheEdge", CreateLinkTestCases::beltCarriesMobsOverTheEdge),
			CreateTestCases.test("chainGoesOverTheEdge", CreateLinkTestCases::chainGoesOverTheEdge),
			CreateTestCases.test("displayLinkReachesOverTheEdge", CreateLinkTestCases::displayLinkReachesOverTheEdge),
			CreateTestCases.test("stationTakesTrackOverTheEdge", CreateLinkTestCases::stationTakesTrackOverTheEdge)
		);
	}

	private static BlockState shaft(Axis axis) {
		return CreateTestCases.axis(AllBlocks.SHAFT.getDefaultState(), axis);
	}

	private static void ground(Edge e, int length) {
		for (int i = -length; i <= -1; i++) {
			for (int k = -1; k <= 1; k++) {
				e.set(e.at(i, -1).south(k), IRON);
				e.set(e.real(e.at(-1, i).south(k)), IRON);
			}
		}
	}

	private static final BlockState IRON = CreateTestCases.IRON;

	/** Two shafts, and a player that leads a belt from the first to the second. */
	private static FakePlayer layBelt(GameTestHelper helper, Edge e, BlockPos from, BlockPos to) {
		e.set(from, shaft(Axis.Z));
		e.set(to, shaft(e.east(Direction.SOUTH).getAxis()));
		FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.BELT_CONNECTOR.asStack(3));
		CreateTestCases.click(player, from);
		CreateTestCases.click(player, to);
		helper.assertTrue(player.getMainHandItem().getCount() == 2, "the belt took " + (3 - player.getMainHandItem().getCount()) + " connectors");
		return player;
	}

	private static BeltBlockEntity belt(Edge e, BlockPos pos) {
		return e.level().getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : null;
	}

	private static Vec3 onCube(SeamLayout layout, Vec3 pos) {
		return layout.cubeOffset(layout.faceIndexAt((int) Math.floor(pos.x)), pos.x, pos.y, pos.z);
	}

	private static void apples(Edge e, BlockPos belt) {
		BlockEntityBehaviour.get(e.level(), belt, DirectBeltInputBehaviour.TYPE).handleInsertion(CreateTestCases.apples(7), Direction.UP, false);
	}

	private static void noneFell(GameTestHelper helper, Edge e) {
		for (BlockPos pos : new BlockPos[] {e.at(0, 0), e.real(e.at(0, -1))}) {
			List<ItemEntity> fell = e.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(4.0));
			helper.assertTrue(fell.isEmpty(), "something fell off: " + fell);
		}
	}

	private static void beltOverTheEdge(GameTestHelper helper, int z, int speed) {
		SeamTests.onEdge(helper, z, e -> {
			ground(e, 6);
			BlockPos from = e.at(-4, 0);
			BlockPos to = e.real(e.at(0, -4));
			layBelt(helper, e, from, to);
			boolean on = speed > 0;
			BlockPos depot = on ? e.real(e.at(0, -5)) : e.at(-5, 0);
			e.set(depot, AllBlocks.DEPOT.getDefaultState());
			CreateTestCases.motor(e, from.south(), Direction.NORTH, speed);
			helper.runAfterDelay(20, () -> {
				List<BlockPos> chain = BeltBlock.getBeltChain(e.level(), from);
				helper.assertTrue(chain.size() == 9 && chain.getFirst().equals(from) && chain.getLast().equals(to) && chain.get(4).equals(e.at(0, 0)), "the belt has the cells " + chain);
				BeltBlockEntity last = belt(e, to);
				helper.assertTrue(last != null && last.beltLength == 9 && last.index == 8 && last.getController().equals(from) && Math.abs(last.getSpeed()) == 64.0F,
					"the far end is " + last + (last == null ? "" : ", " + last.index + " of " + last.beltLength + ", speed " + last.getSpeed()));
				// Along the belt no place is far from the last, and nowhere is it inside the ground.
				Vec3 before = null;
				for (float at = 0.0F; at <= 9.0F; at += 0.05F) {
					Vec3 place = onCube(e.layout(), BeltHelper.getVectorForOffset(belt(e, from), at));
					helper.assertTrue(before == null || before.distanceTo(place) < 0.06, "the belt jumps from " + before + " to " + place + " at " + at);
					before = place;
				}
				apples(e, on ? e.at(-3, 0) : e.real(e.at(0, -3)));
				helper.runAfterDelay(5, () -> helper.succeedWhen(() -> {
					noneFell(helper, e);
					helper.assertTrue(CreateTestCases.held(e, depot).getCount() == 7, "the depot has " + CreateTestCases.held(e, depot));
					// The belt is one: a player takes it apart at any cell, and gets the connector and the shafts.
					helper.assertTrue(belt(e, to) != null, "the belt is gone");
				}));
			});
		});
	}

	private static void beltFitsEveryEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int y = 200;
		int along = 35;
		int inward = y - layout.centerY - 4;
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			for (Direction out : Direction.Plane.HORIZONTAL) {
				Vec3 way = Vec3.atLowerCornerOf(out.getNormal());
				int next = 0;
				while (!layout.sharesSeam(face, next) || SeamInteraction.rotate(layout.motion(face, next), way).y < 0.5) {
					next++;
				}
				int[] m = layout.motion(face, next);
				Direction back = SeamInteraction.rotate(m, Direction.UP);
				Direction side = out.getClockWise();
				Direction thereSide = SeamInteraction.rotate(m, side);
				BlockPos from = new BlockPos(layout.offsetX(face), y, 0).relative(out, inward).relative(side, along);
				BlockPos to = new BlockPos(layout.offsetX(next), y, 0).relative(back, inward).relative(thereSide, along);
				level.getChunk(from);
				level.getChunk(to);
				level.setBlock(from, shaft(side.getAxis()), 3);
				level.setBlock(to, shaft(thereSide.getAxis()), 3);
				String where = " from face " + SeamLayout.FACES[face] + " to " + SeamLayout.FACES[next];
				List<EdgeBelt.Step> cells = EdgeBelt.between(level, from, to);
				helper.assertTrue(cells != null && cells.size() == 9, "the belt" + where + " has the cells " + cells);
				EdgeBelt.create(level, cells);
				BeltBlock.initBelt(level, to);
				BeltBlockEntity controller = (BeltBlockEntity) level.getBlockEntity(from);
				helper.assertTrue(BeltBlock.getBeltChain(level, from).size() == 9 && controller.beltLength == 9, "the belt" + where + " is " + controller.beltLength + " long");
				EdgeBelt.Path path = EdgeBelt.path(controller);
				helper.assertTrue(path != null && path.corner() == 4, "the corner" + where + " is " + path);
				Vec3 middle = onCube(layout, Vec3.atCenterOf(path.at(4).pos()));
				for (float at = 0.0F; at <= 9.0F; at += 0.25F) {
					double far = onCube(layout, BeltHelper.getVectorForOffset(controller, at)).distanceTo(middle);
					helper.assertTrue(Math.abs(far - Math.abs(at - 4.5)) < 1.0E-3, "the belt" + where + " is " + far + " from the corner at " + at);
				}
				// Every cell takes the whole belt with it.
				level.destroyBlock(path.at(3 + (face & 1) * 2).pos(), false);
				for (EdgeBelt.Step cell : cells) {
					helper.assertTrue(!AllBlocks.BELT.has(level.getBlockState(cell.pos())), "a piece of the belt" + where + " stays at " + cell);
				}
				level.removeBlock(from, false);
				level.removeBlock(to, false);
			}
		}
		helper.succeed();
	}

	private static BlockHitResult top(BlockPos pos, Direction toward) {
		return new BlockHitResult(Vec3.atCenterOf(pos).add(toward.getStepX() * 0.3, 0.3, toward.getStepZ() * 0.3), Direction.UP, pos, false);
	}

	/** A player makes a belt longer over the edge with connectors, and shorter again with a wrench. */
	private static void beltGrowsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 300, e -> {
			ground(e, 6);
			BlockPos from = e.at(-3, 0);
			e.set(from, shaft(Axis.Z));
			e.set(e.at(-2, 0), shaft(Axis.Z));
			FakePlayer player = CreateTestCases.player(e.level(), GameType.CREATIVE);
			player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.BELT_CONNECTOR.asStack());
			CreateTestCases.click(player, from);
			CreateTestCases.click(player, e.at(-2, 0));
			BlockPos[] cells = {e.at(-2, 0), e.at(-1, 0), e.at(0, 0), e.real(e.at(0, -1)), e.real(e.at(0, -2))};
			grow(helper, e, player, cells, 0);
		});
	}

	private static Direction facing(Edge e, BlockPos pos) {
		return e.level().getBlockState(pos).getValue(BeltBlock.HORIZONTAL_FACING);
	}

	private static void grow(GameTestHelper helper, Edge e, FakePlayer player, BlockPos[] cells, int at) {
		helper.runAfterDelay(5, () -> {
			BeltBlockEntity controller = belt(e, e.at(-3, 0));
			helper.assertTrue(controller != null && controller.beltLength == at + 2 && belt(e, cells[at]) != null, "with its end at cell " + at + " the belt is "
				+ (controller == null ? "gone" : controller.beltLength + " long"));
			if (at < cells.length - 1) {
				BlockState state = e.level().getBlockState(cells[at]);
				BeltSlicer.useConnector(state, e.level(), cells[at], player, InteractionHand.MAIN_HAND, top(cells[at], facing(e, cells[at])), new BeltSlicer.Feedback());
				grow(helper, e, player, cells, at + 1);
			} else {
				helper.assertTrue(facing(e, cells[at]) == e.east(Direction.DOWN), "the end over the edge faces " + facing(e, cells[at]));
				shrink(helper, e, player, cells, at);
			}
		});
	}

	private static void shrink(GameTestHelper helper, Edge e, FakePlayer player, BlockPos[] cells, int at) {
		BlockState state = e.level().getBlockState(cells[at]);
		BeltSlicer.useWrench(state, e.level(), cells[at], player, InteractionHand.MAIN_HAND, top(cells[at], facing(e, cells[at])), new BeltSlicer.Feedback());
		helper.runAfterDelay(5, () -> {
			BeltBlockEntity controller = belt(e, e.at(-3, 0));
			helper.assertTrue(controller != null && controller.beltLength == at + 1 && belt(e, cells[at]) == null, "cut back to cell " + (at - 1) + " the belt is "
				+ (controller == null ? "gone" : controller.beltLength + " long"));
			helper.assertTrue(e.level().getBlockState(cells[at - 1]).getValue(BeltBlock.PART) == BeltPart.END, "the belt has no end at cell " + (at - 1));
			if (at > 1) {
				shrink(helper, e, player, cells, at - 1);
			} else {
				helper.succeed();
			}
		});
	}

	/** A funnel across the belt on the next face takes from it, after a press-like machine and a side input at that face. */
	private static void beltServesMachinesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -230, e -> {
			ground(e, 6);
			BlockPos from = e.at(-3, 0);
			BlockPos to = e.real(e.at(0, -5));
			layBelt(helper, e, from, to);
			CreateTestCases.motor(e, from.south(), Direction.NORTH, 64);
			Direction on = e.east(Direction.DOWN);
			BlockPos funnel = e.real(e.at(0, -4)).above();
			BlockPos barrel = funnel.relative(on);
			e.set(barrel, Blocks.BARREL.defaultBlockState());
			e.set(funnel, AllBlocks.ANDESITE_BELT_FUNNEL.getDefaultState().setValue(BeltFunnelBlock.HORIZONTAL_FACING, on.getOpposite())
				.setValue(BeltFunnelBlock.SHAPE, BeltFunnelBlock.Shape.RETRACTED));
			helper.runAfterDelay(20, () -> {
				apples(e, from.east());
				// From the side, on the face behind the edge.
				BlockPos second = e.real(e.at(0, -2));
				Direction side = e.east(Direction.SOUTH);
				ItemStack left = BlockEntityBehaviour.get(e.level(), second, DirectBeltInputBehaviour.TYPE).handleInsertion(new ItemStack(Items.APPLE, 3), side, false);
				helper.assertTrue(left.isEmpty(), "the belt over the edge took all but " + left);
				helper.succeedWhen(() -> {
					noneFell(helper, e);
					int apples = ((BarrelBlockEntity) e.level().getBlockEntity(barrel)).countItem(Items.APPLE);
					helper.assertTrue(apples == 10, "the funnel over the edge put " + apples + " apples into the barrel, " + e.level().getBlockState(funnel));
				});
			});
		});
	}

	private static void beltCarriesMobsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -240, e -> {
			ground(e, 8);
			BlockPos from = e.at(-4, 0);
			layBelt(helper, e, from, e.real(e.at(0, -5)));
			CreateTestCases.motor(e, from.south(), Direction.NORTH, 64);
			helper.runAfterDelay(20, () -> {
				Pig pig = EntityType.PIG.create(e.level());
				pig.setNoAi(false);
				pig.moveTo(from.getX() + 1.5, from.getY() + 1.0, from.getZ() + 0.5);
				e.level().addFreshEntity(pig);
				BlockPos end = e.real(e.at(0, -4));
				helper.succeedWhen(() -> {
					helper.assertTrue(pig.isAlive() && pig.getHealth() == pig.getMaxHealth(), "the pig got hurt");
					double far = pig.position().distanceTo(Vec3.atBottomCenterOf(end).add(0.0, 0.8, 0.0));
					helper.assertTrue(far < 1.2, "the pig is at " + pig.position() + ", " + far + " from " + end);
				});
			});
		});
	}

	private static ChainConveyorBlockEntity conveyor(Edge e, BlockPos pos) {
		return (ChainConveyorBlockEntity) e.level().getBlockEntity(pos);
	}

	/** A player leads a chain between two conveyors, and a package goes over it to a frogport and back to where the chain is taken off. */
	private static void chainGoesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -250, e -> {
			BlockPos up = e.at(-5, 4);
			BlockPos east = e.real(e.at(4, -6));
			e.set(up, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
			e.set(east, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
			CreateTestCases.motor(e, up.below(), Direction.UP, 64);
			BlockPos port = east.below(3).relative(e.east(Direction.DOWN), 2);
			e.set(port, AllBlocks.PACKAGE_FROGPORT.getDefaultState());
			FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
			player.setPos(Vec3.atCenterOf(up));
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.CHAIN, 64));
			helper.runAfterDelay(10, () -> {
				new ChainConveyorConnectionPacket(up, east, new ItemStack(Items.CHAIN), true).handle(player);
				// The conveyors are 9 and 10 blocks off each other, and that is what the chain costs.
				int cost = ChainConveyorBlockEntity.getChainCost(new BlockPos(9, -10, 0));
				helper.assertTrue(player.getMainHandItem().getCount() == 64 - cost, "the chain took " + (64 - player.getMainHandItem().getCount()) + ", not " + cost);
				BlockPos connection = east.subtract(up);
				helper.assertTrue(conveyor(e, up).connections.contains(connection) && conveyor(e, east).connections.contains(connection.multiply(-1)), "the conveyors are not connected");
				FrogportBlockEntity frogport = (FrogportBlockEntity) e.level().getBlockEntity(port);
				frogport.addressFilter = "east";
				frogport.target = new PackagePortTarget.ChainConveyorFrogportTarget(east.subtract(port), 45.0F, (BlockPos) null, false);
				frogport.target.setup(frogport, e.level(), port);
				helper.runAfterDelay(40, () -> {
					helper.assertTrue(Math.abs(conveyor(e, east).getSpeed()) == 64.0F && conveyor(e, east).getSpeed() == conveyor(e, up).getSpeed(),
						"the conveyors turn at " + conveyor(e, up).getSpeed() + " and " + conveyor(e, east).getSpeed());
					ChainConveyorBlockEntity.ConnectionStats there = conveyor(e, up).connectionStats.get(connection);
					ChainConveyorBlockEntity.ConnectionStats back = conveyor(e, east).connectionStats.get(connection.multiply(-1));
					helper.assertTrue(Math.abs(there.chainLength() - back.chainLength()) < 1.0E-3 && there.chainLength() > 10.0F && there.chainLength() < 14.0F,
						"the chains are " + there.chainLength() + " and " + back.chainLength() + " long");
					// The end that the first conveyor sees is on the rim of the second.
					Vec3 end = onCube(e.layout(), there.end());
					Vec3 wheel = onCube(e.layout(), Vec3.atBottomCenterOf(east).add(0.0, 6.0 / 16.0, 0.0));
					helper.assertTrue(Math.abs(end.distanceTo(wheel) - 1.25) < 1.0E-3, "the chain ends " + end.distanceTo(wheel) + " from the wheel over the edge");
					ItemStack box = PackageItem.containing(List.of(CreateTestCases.apples(5)));
					PackageItem.addAddress(box, "east");
					conveyor(e, up).addLoopingPackage(new ChainConveyorPackage(0.0F, box));
					helper.runAfterDelay(1, () -> arrives(helper, e, player, up, east, frogport));
				});
			});
		});
	}

	private static void arrives(GameTestHelper helper, Edge e, FakePlayer player, BlockPos up, BlockPos east, FrogportBlockEntity frogport) {
		boolean[] over = {false};
		boolean[] off = {false};
		helper.succeedWhen(() -> {
			over[0] |= !off[0] && conveyor(e, up).getTravellingPackages().values().stream().anyMatch(boxes -> !boxes.isEmpty());
			helper.assertTrue(over[0], "the package does not leave the first wheel");
			ItemStack got = frogport.inventory.getStackInSlot(0);
			helper.assertTrue(PackageItem.isPackage(got), "the frogport over the edge has " + got);
			if (!off[0]) {
				off[0] = true;
				player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
				player.getInventory().clearContent();
				new ChainConveyorConnectionPacket(up, east, ItemStack.EMPTY, false).handle(player);
			}
			int back = player.getInventory().countItem(Items.CHAIN);
			helper.assertTrue(back == ChainConveyorBlockEntity.getChainCost(new BlockPos(9, -10, 0)) && conveyor(e, up).connections.isEmpty() && conveyor(e, east).connections.isEmpty(),
				"the chain is still there, or gave back " + back);
		});
	}

	private static Edge scene(ServerLevel level, int z) {
		SeamLayout layout = SeamLayout.of(level);
		return new Edge(level, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (200 - layout.centerY), 200, z);
	}

	/** For the client run: a belt over the edge, one that runs back, two shafts and two conveyors for the player, and tracks. */
	public static void scene(ServerLevel level) {
		for (int z : new int[] {0, 4}) {
			Edge e = scene(level, z);
			BlockPos from = e.at(-4, 0);
			BlockPos to = e.real(e.at(0, -4));
			e.set(from, shaft(Axis.Z));
			e.set(to, shaft(e.east(Direction.SOUTH).getAxis()));
			if (z == 4) {
				e.set(e.at(0, 0), shaft(Axis.Z));
			}
			EdgeBelt.create(level, EdgeBelt.between(level, from, to));
			CreateTestCases.motor(e, from.south(), Direction.NORTH, z == 0 ? 32 : -32);
			e.set(z == 0 ? e.real(e.at(0, -5)) : e.at(-5, 0), AllBlocks.DEPOT.getDefaultState());
		}
		Edge pick = scene(level, -5);
		pick.set(pick.at(-2, 0), shaft(Axis.Z));
		pick.set(pick.real(pick.at(0, -1)), shaft(pick.east(Direction.SOUTH).getAxis()));
		Edge chain = scene(level, 10);
		chain.set(chain.at(-5, 8), AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		chain.set(chain.real(chain.at(8, -5)), AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		CreateTestCases.motor(chain, chain.at(-5, 7), Direction.UP, 64);
		Edge rails = scene(level, -10);
		CreateTestCases.tracks(rails, 7);
	}

	/** The station of the scene. The tracks take some ticks until they can have one. */
	public static void station(ServerLevel level) {
		Edge rails = scene(level, -10);
		FakePlayer player = CreateTestCases.player(level, GameType.CREATIVE);
		player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.TRACK_STATION.asStack());
		CreateTestCases.click(player, rails.real(rails.at(0, -3)));
		CreateTestCases.click(player, rails.at(-2, -1).south());
	}

	/** Something flat, a block and an upright bottle for each belt of the scene. */
	public static void feed(ServerLevel level, int turn) {
		ItemStack stack = new ItemStack(List.of(Items.APPLE, Items.GOLD_BLOCK, Items.HONEY_BOTTLE).get(turn % 3));
		for (int z : new int[] {0, 4}) {
			Edge e = scene(level, z);
			BlockPos start = z == 0 ? e.at(-4, 0) : e.real(e.at(0, -4));
			BlockEntityBehaviour.get(level, start, DirectBeltInputBehaviour.TYPE).handleInsertion(stack.copy(), Direction.UP, false);
			BlockPos end = z == 0 ? e.real(e.at(0, -5)) : e.at(-5, 0);
			((DepotBlockEntity) level.getBlockEntity(end)).setHeldItem(ItemStack.EMPTY);
		}
	}

	public static void pack(ServerLevel level) {
		Edge e = scene(level, 10);
		BlockPos up = e.at(-5, 8);
		for (int i = 0; i < 3; i++) {
			conveyor(e, up).addTravellingPackage(new ChainConveyorPackage(4.0F * i, PackageItem.containing(List.of(CreateTestCases.apples(5)))), e.real(e.at(8, -5)).subtract(up));
		}
	}

	private static void displayLinkReachesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -260, e -> {
			ground(e, 6);
			BlockPos sign = e.real(e.at(0, -4));
			e.set(sign, Blocks.OAK_SIGN.defaultBlockState());
			BlockPos source = e.at(-4, 0);
			e.set(source, AllBlocks.SPEEDOMETER.getDefaultState());
			FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
			player.setPos(Vec3.atCenterOf(source.above(2)));
			player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.DISPLAY_LINK.asStack());
			CreateTestCases.click(player, sign);
			CreateTestCases.click(player, source);
			helper.assertTrue(e.level().getBlockEntity(source.above()) instanceof DisplayLinkBlockEntity, "the link was not placed: " + e.level().getBlockState(source.above()));
			DisplayLinkBlockEntity link = (DisplayLinkBlockEntity) e.level().getBlockEntity(source.above());
			helper.assertTrue(link.getTargetPosition().equals(sign), "the link leads to " + link.getTargetPosition() + ", not to " + sign);
			CompoundTag tag = link.saveWithFullMetadata(e.level().registryAccess());
			CompoundTag config = new CompoundTag();
			config.putString("Id", "create:kinetic_speed");
			tag.put("Source", config);
			link.loadWithComponents(tag, e.level().registryAccess());
			helper.runAfterDelay(5, link::updateGatheredData);
			helper.succeedWhen(() -> {
				String text = ((SignBlockEntity) e.level().getBlockEntity(sign)).getFrontText().getMessage(0, false).getString();
				helper.assertTrue(link.activeTarget != null && !text.isEmpty(), "the sign over the edge shows '" + text + "', target " + link.activeTarget);
			});
		});
	}

	private static void stationTakesTrackOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -270, e -> {
			ground(e, 8);
			CreateTestCases.tracks(e, 7);
			BlockPos track = e.real(e.at(0, -3));
			BlockPos floor = e.at(-2, -1).north();
			e.set(floor, IRON);
			FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
			player.setPos(Vec3.atCenterOf(track.above(2)));
			player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.TRACK_STATION.asStack());
			helper.runAfterDelay(10, () -> {
				CreateTestCases.click(player, track);
				CreateTestCases.click(player, floor);
				helper.succeedWhen(() -> {
					StationBlockEntity station = e.level().getBlockEntity(floor.above()) instanceof StationBlockEntity there ? there : null;
					helper.assertTrue(station != null, "the station was not placed: " + e.level().getBlockState(floor.above()));
					helper.assertTrue(station.edgePoint.getGlobalPosition().equals(track) && station.getStation() != null, "the station has the track "
						+ station.edgePoint.getGlobalPosition() + " and " + station.getStation());
				});
			});
		});
	}
}

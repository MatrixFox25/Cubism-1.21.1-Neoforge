package dev.cubism.neoforge.test;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;
import com.simibubi.create.content.contraptions.piston.PistonExtensionPoleBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.entity.AddTrainPacket;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.CurvedTrackDestroyPacket;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackBlockItem;
import com.simibubi.create.content.trains.track.TrackPlacement;
import com.simibubi.create.content.trains.track.TrackShape;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import io.netty.buffer.Unpooled;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

/**
 * Machines of Create at the edge between the up and east faces of a Tiny cube, as {@link SeamTests} for blocks. The ground
 * of the up face ends under {@code at(-1, 0)} and that of the east face beside {@code at(0, -1)}. The corner between the
 * two, {@code at(0, 0)}, is over neither.
 */
public final class CreateTestCases {
	private static final BlockState IRON = Blocks.IRON_BLOCK.defaultBlockState();

	private CreateTestCases() {}

	static Collection<TestFunction> all() {
		return List.of(
			test("shaftGoesOverTheEdge", CreateTestCases::shaftGoesOverTheEdge),
			test("gearboxTurnsTheEdge", CreateTestCases::gearboxTurnsTheEdge),
			test("cogsMeshOverTheEdge", CreateTestCases::cogsMeshOverTheEdge),
			test("pumpPushesOverTheEdge", helper -> pumpOverTheEdge(helper, -10, true)),
			test("pumpPullsOverTheEdge", helper -> pumpOverTheEdge(helper, -30, false)),
			test("chuteDropsOverTheEdge", CreateTestCases::chuteDropsOverTheEdge),
			test("funnelTakesOverTheEdge", CreateTestCases::funnelTakesOverTheEdge),
			test("beltGoesAroundTheEdge", CreateTestCases::beltGoesAroundTheEdge),
			test("ejectorThrowsOverTheEdge", CreateTestCases::ejectorThrowsOverTheEdge),
			test("armReachesOverTheEdge", CreateTestCases::armReachesOverTheEdge),
			test("linkReachesOverTheEdge", CreateTestCases::linkReachesOverTheEdge),
			test("pistonPutsBlocksOverTheEdge", CreateTestCases::pistonPutsBlocksOverTheEdge),
			test("tracksJoinAtTheEdge", CreateTestCases::tracksJoinAtTheEdge),
			test("trainGoesOverTheEdge", helper -> trainOverTheEdge(helper, 70, 0.4)),
			test("trainComesBackOverTheEdge", helper -> trainOverTheEdge(helper, 90, -0.4)),
			test("trainFindsStationOverTheEdge", helper -> trainFindsStationOverTheEdge(helper, 110, 0)),
			test("curveBendsOverTheEdge", CreateTestCases::curveBendsOverTheEdge),
			test("curveFitsEveryEdge", CreateTestCases::curveFitsEveryEdge),
			test("trainGoesOverTheBend", helper -> withTrain(helper, 130, 6, (e, train) -> new Ride(helper, e, train, 0.4, true, 0.8).start())),
			test("trainFindsStationOverTheBend", helper -> trainFindsStationOverTheEdge(helper, 150, 6))
		);
	}

	private static TestFunction test(String name, Consumer<GameTestHelper> body) {
		return new TestFunction("defaultBatch", name.toLowerCase(java.util.Locale.ROOT), "cubism:empty", 1200, 0L, true, body);
	}

	private static BlockEntity blockEntity(Edge e, BlockPos pos) {
		return e.level().getBlockEntity(e.real(pos));
	}

	private static float speed(Edge e, BlockPos pos) {
		return blockEntity(e, pos) instanceof KineticBlockEntity kinetic ? kinetic.getSpeed() : Float.NaN;
	}

	private static BlockState axis(BlockState state, Axis axis) {
		return state.setValue(BlockStateProperties.AXIS, axis);
	}

	private static void motor(Edge e, BlockPos pos, Direction facing, int speed) {
		e.set(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(DirectionalKineticBlock.FACING, facing));
		BlockEntityBehaviour.get(e.level(), pos, ScrollValueBehaviour.TYPE).setValue(speed);
	}

	private static void spins(GameTestHelper helper, Edge e, BlockPos pos, double speed) {
		helper.succeedWhen(() -> helper.assertTrue(Math.abs(speed(e, pos)) == speed, "over the edge the speed is " + speed(e, pos) + ", not " + speed));
	}

	/** A shaft out over the edge is stored as one that stands up on the next face. */
	private static void shaftGoesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 10, e -> {
			motor(e, e.at(-2, 0), Direction.EAST, 32);
			for (int i = -1; i <= 3; i++) {
				e.set(e.at(i, 0), axis(AllBlocks.SHAFT.getDefaultState(), Axis.X));
			}
			spins(helper, e, e.at(3, 0), 32.0);
		});
	}

	private static void gearboxTurnsTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 30, e -> {
			motor(e, e.at(-2, 0), Direction.EAST, 32);
			e.set(e.at(-1, 0), axis(AllBlocks.SHAFT.getDefaultState(), Axis.X));
			e.set(e.at(0, 0), axis(AllBlocks.GEARBOX.getDefaultState(), Axis.Z));
			e.set(e.at(0, -1), axis(AllBlocks.SHAFT.getDefaultState(), Axis.Y));
			e.set(e.at(0, -2), axis(AllBlocks.SHAFT.getDefaultState(), Axis.Y));
			spins(helper, e, e.at(0, -2), 32.0);
		});
	}

	/** Cogs mesh sideways, and a large cog turns a small one diagonally at double speed. */
	private static void cogsMeshOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 50, e -> {
			BlockPos start = e.at(-1, 0);
			motor(e, start.south(), Direction.NORTH, 32);
			e.set(start, axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.Z));
			e.set(e.at(0, 0), axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.Z));
			e.set(e.at(1, 0), axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.Z));
			e.set(e.at(1, 0).north(), axis(AllBlocks.LARGE_COGWHEEL.getDefaultState(), Axis.Z));
			e.set(e.at(2, -1).north(), axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.Z));
			spins(helper, e, e.at(2, -1).north(), 64.0);
		});
	}

	private static BlockState pipe(Direction... sides) {
		BlockState state = AllBlocks.FLUID_PIPE.getDefaultState();
		for (Direction side : Direction.values()) {
			state = state.setValue(FluidPipeBlock.PROPERTY_BY_DIRECTION.get(side), List.of(sides).contains(side));
		}
		return state;
	}

	private static IFluidHandler tank(Edge e, BlockPos pos) {
		return e.level().getCapability(Capabilities.FluidHandler.BLOCK, e.real(pos), null);
	}

	/** A pump on the up face moves water between a tank there and one on the east face, through pipes around the corner. */
	private static void pumpOverTheEdge(GameTestHelper helper, int z, boolean out) {
		SeamTests.onEdge(helper, z, e -> {
			BlockPos near = e.at(-3, 0);
			BlockPos far = e.at(0, -3);
			e.set(near, AllBlocks.FLUID_TANK.getDefaultState());
			e.set(e.at(-1, 0), pipe(Direction.WEST, Direction.EAST));
			e.set(e.at(0, 0), pipe(Direction.WEST, Direction.DOWN));
			e.set(e.at(0, -1), pipe(Direction.UP, Direction.DOWN));
			e.set(e.at(0, -2), pipe(Direction.UP, Direction.DOWN));
			e.set(far, AllBlocks.FLUID_TANK.getDefaultState());
			e.set(e.at(-2, 0), AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, out ? Direction.EAST : Direction.WEST));
			motor(e, e.at(-3, 1), Direction.EAST, 64);
			e.set(e.at(-2, 1), axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.X));
			BlockPos from = out ? near : far;
			BlockPos to = out ? far : near;
			tank(e, from).fill(new FluidStack(Fluids.WATER, 4000), IFluidHandler.FluidAction.EXECUTE);
			helper.succeedWhen(() -> {
				int came = tank(e, to).getFluidInTank(0).getAmount();
				int left = tank(e, from).getFluidInTank(0).getAmount();
				helper.assertTrue(came >= 1000 && came + left >= 3500 && came + left <= 4000, came + " mB came over the edge, " + left + " left");
			});
		});
	}

	private static int count(Edge e, BlockPos pos) {
		return blockEntity(e, pos) instanceof BarrelBlockEntity barrel ? barrel.countItem(Items.APPLE) : -1;
	}

	private static ItemStack apples(int count) {
		return new ItemStack(Items.APPLE, count);
	}

	private static void chuteDropsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -50, e -> {
			e.set(e.at(0, -1), Blocks.BARREL.defaultBlockState());
			e.set(e.at(0, 0), AllBlocks.CHUTE.getDefaultState());
			helper.runAfterDelay(5, () -> {
				ItemHandlerHelper.insertItem(e.level().getCapability(Capabilities.ItemHandler.BLOCK, e.at(0, 0), Direction.UP), apples(5), false);
				helper.succeedWhen(() -> helper.assertTrue(count(e, e.at(0, -1)) == 5, "the barrel over the edge has " + count(e, e.at(0, -1)) + " apples"));
			});
		});
	}

	private static void funnelTakesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -70, e -> {
			e.set(e.at(0, -1), Blocks.BARREL.defaultBlockState());
			((BarrelBlockEntity) blockEntity(e, e.at(0, -1))).setItem(0, apples(3));
			e.set(e.at(0, 0), AllBlocks.ANDESITE_FUNNEL.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP)
				.setValue(FunnelBlock.EXTRACTING, true));
			helper.succeedWhen(() -> helper.assertTrue(count(e, e.at(0, -1)) == 0, "the funnel left " + count(e, e.at(0, -1)) + " apples"));
		});
	}

	private static ItemStack held(Edge e, BlockPos pos) {
		return blockEntity(e, pos) instanceof DepotBlockEntity depot ? depot.getHeldItem() : ItemStack.EMPTY;
	}

	/** Two belts, one on each face, and a depot at the end of the second. */
	private static void belts(Edge e) {
		BlockState shaft = axis(AllBlocks.SHAFT.getDefaultState(), Axis.Z);
		for (BlockPos pos : new BlockPos[] {e.at(-4, 0), e.at(-1, 0), e.at(0, -1), e.at(0, -4)}) {
			e.set(pos, shaft);
		}
		BeltConnectorItem.createBelts(e.level(), e.at(-4, 0), e.at(-1, 0));
		BeltConnectorItem.createBelts(e.level(), e.real(e.at(0, -1)), e.real(e.at(0, -4)));
		// The belts turn alike in the frame of the up face, so on both the top runs away from the start.
		motor(e, e.at(-4, 0).south(), Direction.NORTH, 64);
		BlockPos far = e.real(e.at(0, -4)).relative(e.east(Direction.SOUTH));
		motor(e, far, e.east(Direction.NORTH), 64);
		// A depot cannot lie on its side, so it goes to the place on the east face.
		e.set(e.real(e.at(0, -5)), AllBlocks.DEPOT.getDefaultState());
	}

	private static void beltGoesAroundTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -90, e -> {
			belts(e);
			helper.runAfterDelay(20, () -> {
				BlockEntityBehaviour.get(e.level(), e.at(-3, 0), DirectBeltInputBehaviour.TYPE).handleInsertion(apples(7), Direction.UP, false);
				boolean[] fell = {false};
				helper.succeedWhen(() -> {
					for (BlockPos pos : new BlockPos[] {e.at(0, 0), e.real(e.at(0, -1))}) {
						fell[0] |= !e.level().getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(6.0)).isEmpty();
					}
					helper.assertTrue(held(e, e.at(0, -5)).getCount() == 7, "the depot has " + held(e, e.at(0, -5))
						+ ", speeds " + speed(e, e.at(-1, 0)) + " and " + speed(e, e.at(0, -4)));
					helper.assertTrue(!fell[0], "the apples fell off between the belts");
				});
			});
		});
	}

	/** The target is a depot on the side of the next face. */
	private static void ejectorThrowsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -110, e -> {
			for (int i = -4; i < 0; i++) {
				e.set(e.at(i, -1), IRON);
				e.set(e.at(-1, -1 + i), IRON);
			}
			BlockPos ejector = e.at(-3, 0);
			BlockPos target = e.at(0, -2);
			e.set(ejector, AllBlocks.WEIGHTED_EJECTOR.getDefaultState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
			motor(e, ejector.south(), Direction.NORTH, 128);
			e.set(e.real(target), AllBlocks.DEPOT.getDefaultState());
			EjectorBlockEntity thrower = (EjectorBlockEntity) e.level().getBlockEntity(ejector);
			thrower.setTarget(3, -2);
			helper.runAfterDelay(40, () -> {
				ItemHandlerHelper.insertItem(e.level().getCapability(Capabilities.ItemHandler.BLOCK, ejector, Direction.UP), apples(1), false);
				helper.succeedWhen(() -> helper.assertTrue(held(e, target).getCount() == 1, "the depot has " + held(e, target) + ", the ejector "
					+ held(e, ejector) + ", its speed " + thrower.getSpeed()));
			});
		});
	}

	/** An arm on the up face, which takes from a depot there and puts on one of the east face. */
	private static ArmBlockEntity arm(Edge e) {
		BlockPos arm = e.at(-1, 0);
		BlockPos from = e.at(-3, 0);
		BlockPos to = e.real(e.at(0, -2));
		e.set(from, AllBlocks.DEPOT.getDefaultState());
		e.set(to, AllBlocks.DEPOT.getDefaultState());
		e.set(arm, AllBlocks.MECHANICAL_ARM.getDefaultState());
		// An arm turns by the cog in its base.
		e.set(arm.north(), axis(AllBlocks.COGWHEEL.getDefaultState(), Axis.Y));
		motor(e, arm.north().below(), Direction.UP, 128);
		((DepotBlockEntity) blockEntity(e, from)).setHeldItem(apples(4));
		ListTag points = new ListTag();
		for (BlockPos pos : new BlockPos[] {from, to}) {
			ArmInteractionPoint point = ArmInteractionPoint.create(e.level(), pos, e.level().getBlockState(pos));
			if (pos == from ^ point.getMode() == ArmInteractionPoint.Mode.TAKE) {
				point.cycleMode();
			}
			points.add(point.serialize(arm));
		}
		ArmBlockEntity machine = (ArmBlockEntity) e.level().getBlockEntity(arm);
		CompoundTag tag = machine.saveWithFullMetadata(e.level().registryAccess());
		tag.put("InteractionPoints", points);
		machine.loadWithComponents(tag, e.level().registryAccess());
		return machine;
	}

	private static void armReachesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -130, e -> {
			ArmBlockEntity machine = arm(e);
			BlockPos to = e.at(0, -2);
			helper.succeedWhen(() -> helper.assertTrue(held(e, to).getCount() == 4, "the depot over the edge has " + held(e, to) + ", speed " + machine.getSpeed()));
		});
	}

	private static void linkReachesOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -150, e -> {
			BlockState link = AllBlocks.REDSTONE_LINK.getDefaultState().setValue(BlockStateProperties.FACING, Direction.UP);
			BlockPos sender = e.at(-2, 0);
			BlockPos receiver = e.real(e.at(0, -3));
			e.set(sender.below(), IRON);
			e.set(receiver.below(), IRON);
			e.set(sender, link);
			e.set(receiver, link);
			// Create sets a receiver up only when a link turns into one, as with a wrench.
			helper.runAfterDelay(5, () -> e.set(receiver, link.setValue(RedstoneLinkBlock.RECEIVER, true)));
			helper.runAfterDelay(10, () -> {
				helper.assertTrue(!e.level().getBlockState(receiver).getValue(BlockStateProperties.POWERED), "the receiver has power without a signal");
				e.set(sender.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
				helper.succeedWhen(() -> helper.assertTrue(e.level().getBlockState(receiver).getValue(BlockStateProperties.POWERED), "the receiver has no power"));
			});
		});
	}

	/** A piston pushes a barrel out over the edge, where its place is one of the next face. */
	private static void pistonPutsBlocksOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -170, e -> {
			for (int i = -7; i <= -5; i++) {
				e.set(e.at(i, 0), AllBlocks.PISTON_EXTENSION_POLE.getDefaultState().setValue(PistonExtensionPoleBlock.FACING, Direction.EAST));
			}
			e.set(e.at(-3, 0), IRON);
			e.set(e.at(-2, 0), Blocks.BARREL.defaultBlockState());
			((BarrelBlockEntity) blockEntity(e, e.at(-2, 0))).setItem(4, apples(9));
			e.set(e.at(-4, 0), AllBlocks.MECHANICAL_PISTON.getDefaultState().setValue(DirectionalKineticBlock.FACING, Direction.EAST));
			Direction side = e.level().getBlockState(e.at(-4, 0)).getBlock() instanceof IRotate rotate
				&& rotate.getRotationAxis(e.level().getBlockState(e.at(-4, 0))) == Axis.Z ? Direction.SOUTH : Direction.UP;
			motor(e, e.at(-4, 0).relative(side), side.getOpposite(), 32);
			helper.runAfterDelay(100, () -> {
				if (count(e, e.at(1, 0)) != 9) {
					// The piston goes the other way with this turn.
					BlockEntityBehaviour.get(e.level(), e.at(-4, 0).relative(side), ScrollValueBehaviour.TYPE).setValue(-32);
				}
				helper.succeedWhen(() -> {
					helper.assertTrue(e.level().getBlockState(e.at(0, 0)).is(Blocks.IRON_BLOCK), "the piston did not move");
					helper.assertTrue(count(e, e.at(1, 0)) == 9, "the barrel over the edge has " + count(e, e.at(1, 0)) + " apples");
				});
			});
		});
	}

	/** Tracks of {@code length} blocks from the edge on both faces, with ground under them. */
	private static void tracks(Edge e, int length) {
		BlockState track = AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO);
		Axis down = e.east(Direction.DOWN).getAxis();
		for (int i = 1; i <= length; i++) {
			e.set(e.at(-i, -1), IRON);
			e.set(e.real(e.at(-1, -i)), IRON);
			e.set(e.at(-i, 0), track);
			e.set(e.real(e.at(0, -i)), track.setValue(TrackBlock.SHAPE, down == Axis.X ? TrackShape.XO : TrackShape.ZO));
		}
	}

	private static TrackNodeLocation end(Edge e, BlockPos pos, Direction side) {
		return new TrackNodeLocation(Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5))).in(e.level().dimension());
	}

	private static TrackEdge link(Edge e) {
		TrackNodeLocation up = end(e, e.at(-1, 0), Direction.EAST);
		TrackNodeLocation east = end(e, e.real(e.at(0, -1)), e.east(Direction.UP));
		TrackGraph graph = Create.RAILWAYS.getGraph(e.level(), up);
		TrackNode here = graph == null ? null : graph.locateNode(up);
		TrackNode there = graph == null ? null : graph.locateNode(east);
		return here == null || there == null ? null : graph.getConnectionsFrom(here).get(there);
	}

	private static void tracksJoinAtTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -190, e -> {
			tracks(e, 4);
			helper.runAfterDelay(20, () -> {
				TrackEdge link = link(e);
				helper.assertTrue(link != null, "the tracks on the two faces are not joined");
				helper.assertTrue(link.getLength() == 0.0 && link.isInterDimensional(), "the link has the length " + link.getLength());
				e.level().destroyBlock(e.real(e.at(0, -1)), false);
				helper.runAfterDelay(20, () -> {
					helper.assertTrue(link(e) == null, "the link stays without its track");
					Axis down = e.east(Direction.DOWN).getAxis();
					e.set(e.real(e.at(0, -1)), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, down == Axis.X ? TrackShape.XO : TrackShape.ZO));
					helper.runAfterDelay(20, () -> {
						helper.assertTrue(link(e) != null, "the tracks are not joined again");
						e.level().destroyBlock(e.at(-1, 0), false);
						helper.runAfterDelay(20, () -> {
							helper.assertTrue(link(e) == null, "the link stays without the track of the up face");
							helper.succeed();
						});
					});
				});
			});
		});
	}

	private static FakePlayer player(ServerLevel level, GameType mode) {
		FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "[Tracks]"));
		player.setGameMode(mode);
		return player;
	}

	/** What a player does with a track in the hand on a block: the first click picks a track, and the second leads to the block. */
	private static void click(ServerPlayer player, BlockPos pos) {
		BlockHitResult hit = new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0.0, 1.0, 0.0), Direction.UP, pos, false);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
	}

	private static BezierConnection curve(Level level, BlockPos from, BlockPos to) {
		return level.getBlockEntity(from) instanceof TrackBlockEntity track ? track.getConnections().get(to) : null;
	}

	/** Bends the tracks over the edge with a curve, and takes the corner away: its tracks, and the ground that a train would go through. */
	private static void bend(Edge e, int radius) {
		BlockPos from = e.at(-1 - radius, 0);
		BlockPos to = e.real(e.at(0, -1 - radius));
		FakePlayer player = player(e.level(), GameType.CREATIVE);
		ItemStack stack = AllBlocks.TRACK.asStack();
		TrackBlockItem.select(e.level(), from, new Vec3(1.0, 0.0, 0.0), stack);
		TrackPlacement.tryConnect(e.level(), player, to, e.level().getBlockState(to), stack, false, false);
		for (int i = 0; i <= radius; i++) {
			for (int j = 0; j <= radius; j++) {
				boolean ends = i == radius || j == radius;
				if (ends || i * i + j * j < (radius - 2) * (radius - 2)) {
					continue;
				}
				for (int k = -1; k <= 1; k++) {
					// The middle of the curve is radius blocks behind the edge and as many below it.
					e.set(e.real(e.at(i - radius, j - radius).offset(0, 0, k)), Blocks.AIR.defaultBlockState());
				}
			}
			for (BlockPos rest : new BlockPos[] {e.at(-i, 0), e.real(e.at(0, -i))}) {
				if (i > 0) {
					e.set(rest, Blocks.AIR.defaultBlockState());
				}
			}
		}
	}

	private static TrackEdge bentEdge(Edge e, BlockPos from, BlockPos to) {
		TrackNodeLocation here = end(e, from, Direction.EAST);
		TrackNodeLocation there = end(e, to, e.east(Direction.UP));
		TrackGraph graph = Create.RAILWAYS.getGraph(e.level(), here);
		TrackNode node1 = graph == null ? null : graph.locateNode(here);
		TrackNode node2 = graph == null ? null : graph.locateNode(there);
		return node1 == null || node2 == null ? null : graph.getConnectionsFrom(node1).get(node2);
	}

	private static void sameCurve(GameTestHelper helper, BezierConnection curve, BezierConnection read, String how) {
		for (double t = 0.0; t <= 1.0; t += 0.25) {
			helper.assertTrue(curve.getPosition(t).distanceTo(read.getPosition(t)) < 1.0E-4, how + " the curve is at " + read.getPosition(t) + ", not " + curve.getPosition(t));
		}
	}

	private static void curveBendsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 170, e -> {
			ServerLevel level = e.level();
			BlockPos from = e.at(-8, 0);
			BlockPos to = e.real(e.at(0, -8));
			BlockPos picked = e.real(e.at(-1, -10));
			BlockPos beside = e.real(e.at(-1, -10).south());
			e.set(beside, IRON);
			for (int i = 8; i <= 12; i++) {
				e.set(e.at(-i, -1), IRON);
				e.set(e.at(-i, 0), AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, TrackShape.XO));
				e.set(e.real(e.at(-1, -i)), IRON);
			}
			FakePlayer player = player(level, GameType.SURVIVAL);
			player.moveTo(e.last() - 9.5, e.y(), e.z() + 1.5, -90.0F, 40.0F);
			player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.TRACK.asStack(64));
			helper.runAfterDelay(20, () -> {
				click(player, from);
				click(player, beside);
				helper.assertTrue(!level.getBlockState(from).getValue(TrackBlock.HAS_BE) && player.getMainHandItem().getCount() == 64, "a curve goes to a place beside the line of the track");
				click(player, picked);
				BezierConnection curve = curve(level, from, to);
				helper.assertTrue(curve != null && curve(level, to, from) != null, "there is no curve between the tracks of the two faces");
				helper.assertTrue(Math.abs(curve.getLength() - 7.0 * Math.PI / 2.0) < 0.05, "the curve is " + curve.getLength() + " blocks long");
				int left = player.getMainHandItem().getCount();
				helper.assertTrue(left == 64 - 3 - curve.getTrackItemCost(), left + " tracks are left of 64 after a curve of " + curve.getTrackItemCost());
				sameCurve(helper, curve, new BezierConnection(curve.write(from), from), "loaded,");
				FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
				curve.write(buffer);
				sameCurve(helper, curve, new BezierConnection(buffer), "sent,");
				helper.assertTrue(buffer.readableBytes() == 0, "the packet of a curve has bytes left");
				helper.runAfterDelay(10, () -> {
					alongTheBend(helper, e, bentEdge(e, from, to));
					alongTheBend(helper, e, bentBack(e, from, to));
					new CurvedTrackDestroyPacket(from, to, from, false).handle(player);
					helper.assertTrue(curve(level, from, to) == null && curve(level, to, from) == null, "the curve stays after it is broken");
					int items = level.getEntitiesOfClass(ItemEntity.class, new AABB(from).inflate(12.0)).stream().mapToInt(item -> item.getItem().getCount()).sum()
						+ level.getEntitiesOfClass(ItemEntity.class, new AABB(to).inflate(12.0)).stream().mapToInt(item -> item.getItem().getCount()).sum();
					helper.assertTrue(items >= curve.getTrackItemCost() - 1, "the curve dropped " + items + " tracks of " + curve.getTrackItemCost());
					player.setItemInHand(InteractionHand.MAIN_HAND, AllBlocks.TRACK.asStack(64));
					helper.runAfterDelay(10, () -> {
						helper.assertTrue(bentEdge(e, from, to) == null, "trains still find the broken curve");
						// Now from the other face, so that the curve is stored there.
						click(player, to);
						click(player, from);
						helper.assertTrue(curve(level, to, from) != null && curve(level, to, from).isPrimary() && curve(level, from, to) != null, "there is no curve from the other face");
						helper.runAfterDelay(10, () -> {
							alongTheBend(helper, e, bentEdge(e, from, to));
							new CurvedTrackDestroyPacket(to, from, to, false).handle(player);
							helper.assertTrue(curve(level, from, to) == null && curve(level, to, from) == null, "the curve of the other face stays after it is broken");
							click(player, from);
							click(player, to);
							helper.runAfterDelay(10, () -> {
								helper.assertTrue(bentEdge(e, from, to) != null, "the third curve is not there");
								level.destroyBlock(to, true);
								helper.runAfterDelay(10, () -> {
									helper.assertTrue(curve(level, from, to) == null && bentEdge(e, from, to) == null, "the curve stays without the track at its end");
									helper.succeed();
								});
							});
						});
					});
				});
			});
		});
	}

	private static TrackEdge bentBack(Edge e, BlockPos from, BlockPos to) {
		TrackGraph graph = Create.RAILWAYS.getGraph(e.level(), end(e, from, Direction.EAST));
		TrackEdge edge = bentEdge(e, from, to);
		return edge == null ? null : graph.getConnectionsFrom(edge.node2).get(edge.node1);
	}

	/** The way of a train on the curve of 7 blocks is a quarter of a circle on the cube, and its up points away from the middle. */
	private static void alongTheBend(GameTestHelper helper, Edge e, TrackEdge edge) {
		helper.assertTrue(edge != null && edge.isTurn() && !edge.isInterDimensional(), "trains find no curve over the edge");
		Vec3 middle = onCube(e, Vec3.atLowerCornerOf(e.at(-7, -7)).add(0.0, 0.0, 0.5));
		int[] faces = new int[2];
		for (int i = 0; i <= 40; i++) {
			Vec3 pos = edge.getPosition(null, i / 40.0);
			Vec3 out = onCube(e, pos).subtract(middle);
			Vec3 up = onCube(e, pos.add(edge.getNormal(null, i / 40.0))).subtract(onCube(e, pos));
			helper.assertTrue(Math.abs(out.length() - 7.0) < 0.05, "at " + i + "/40 the curve is " + out.length() + " blocks from its middle, at " + pos);
			helper.assertTrue(up.dot(out.normalize()) > 0.999, "at " + i + "/40 the up of the curve is " + up + ", not " + out.normalize());
			helper.assertTrue(e.layout().pastWedge(CubeTracks.face(e.layout(), pos), pos.x, pos.y, pos.z) < 1.0E-6, "at " + i + "/40 the curve is past the edge at " + pos);
			faces[i / 21] = CubeTracks.face(e.layout(), pos);
		}
		helper.assertTrue(faces[0] != faces[1], "all of the curve is on one face");
	}

	/** A curve between two tracks at each of the edges of the cube, from both sides, meets both of them. */
	private static void curveFitsEveryEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int y = 200;
		int along = 23;
		int inward = y - layout.centerY - 8;
		FakePlayer player = player(level, GameType.CREATIVE);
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
				BlockPos from = new BlockPos(layout.offsetX(face), y, 0).relative(out, inward).relative(side, along);
				BlockPos to = new BlockPos(layout.offsetX(next), y, 0).relative(back, inward).relative(SeamInteraction.rotate(m, side), along);
				for (BlockPos pos : new BlockPos[] {from, to}) {
					level.getChunk(pos);
					Direction runs = pos == from ? out : back;
					level.setBlock(pos.below(), IRON, 3);
					level.setBlock(pos, AllBlocks.TRACK.getDefaultState().setValue(TrackBlock.SHAPE, runs.getAxis() == Axis.X ? TrackShape.XO : TrackShape.ZO), 3);
				}
				ItemStack stack = AllBlocks.TRACK.asStack();
				TrackBlockItem.select(level, from, way.reverse(), stack);
				TrackPlacement.tryConnect(level, player, to, level.getBlockState(to), stack, false, false);
				String where = "from face " + SeamLayout.FACES[face] + " to " + SeamLayout.FACES[next];
				BezierConnection curve = curve(level, from, to);
				helper.assertTrue(curve != null, "no curve " + where);
				helper.assertTrue(Math.abs(curve.getRadius() - 7.0) < 1.0E-3, "the radius " + where + " is " + curve.getRadius());
				Vec3 last = SeamInteraction.move(m, curve.getPosition(1.0));
				helper.assertTrue(last.distanceTo(Vec3.atBottomCenterOf(to).add(Vec3.atLowerCornerOf(back.getNormal()).scale(0.5))) < 1.0E-3, "the curve " + where + " ends at " + last + ", not at the track " + to);
				level.removeBlock(from, false);
				level.removeBlock(to, false);
			}
		}
		helper.succeed();
	}

	/** A point of the track on the up face, {@code distance} blocks before the edge and on the way to it. */
	private static TravellingPoint point(Edge e, TrackGraph graph, double distance) {
		int cell = (int) Math.floor(distance);
		TrackNodeLocation from = end(e, e.at(-1 - cell, 0), Direction.WEST);
		TrackNodeLocation to = end(e, e.at(-1 - cell, 0), Direction.EAST);
		for (int i = cell; graph.locateNode(from) == null; i++) {
			from = end(e, e.at(-1 - i, 0), Direction.WEST);
		}
		for (int i = cell; graph.locateNode(to) == null; i--) {
			to = end(e, e.at(-1 - i, 0), Direction.EAST);
		}
		TrackNode node1 = graph.locateNode(from);
		TrackNode node2 = graph.locateNode(to);
		TrackEdge edge = graph.getConnectionsFrom(node1).get(node2);
		return new TravellingPoint(node1, node2, edge, edge.getLength() - (distance - to.getLocation().distanceTo(end(e, e.at(-1, 0), Direction.EAST).getLocation())), false);
	}

	/** A carriage of iron with two bogeys and a seat. {@code first} is where its front bogey stands, in blocks before the edge. */
	private static Carriage carriage(Edge e, TrackGraph graph, int first, int length, List<CarriageContraption> contraptions) {
		BlockPos front = e.at(-1 - first, 1);
		BlockPos back = e.at(-1 - first - length, 1);
		for (BlockPos pos : new BlockPos[] {front, back}) {
			e.set(pos, ((TrackBlock) AllBlocks.TRACK.get()).getBogeyAnchor(e.level(), pos.below(), e.level().getBlockState(pos.below())));
		}
		for (int i = 0; i <= length; i++) {
			e.set(e.at(-1 - first - i, 2), IRON);
		}
		e.set(e.at(-1 - first - 1, 3), AllBlocks.SEATS.get(DyeColor.RED).getDefaultState());
		e.level().addFreshEntity(new SuperGlueEntity(e.level(), new AABB(Vec3.atLowerCornerOf(back), Vec3.atLowerCornerOf(front.offset(1, 3, 1)))));
		// Create assembles a train from its front to its back, and the way it drives is the other one.
		CarriageContraption contraption = new CarriageContraption(Direction.WEST);
		try {
			if (!contraption.assemble(e.level(), front)) {
				throw new IllegalStateException("no carriage");
			}
		} catch (AssemblyException ex) {
			throw new IllegalStateException(ex.component.getString());
		}
		contraptions.add(contraption);
		AbstractBogeyBlock<?> type = (AbstractBogeyBlock<?>) AllBlocks.SMALL_BOGEY.get();
		double wheels = type.getWheelPointSpacing() / 2.0;
		CarriageBogey[] bogeys = new CarriageBogey[2];
		for (int i = 0; i < 2; i++) {
			double middle = first + i * length + 0.5;
			bogeys[i] = new CarriageBogey(type, false, new CompoundTag(), point(e, graph, middle - wheels), point(e, graph, middle + wheels));
		}
		return new Carriage(bogeys[0], bogeys[1], length);
	}

	/** A train of two carriages on the tracks of the up face, {@code back} blocks away from the edge. */
	private static Train train(Edge e, int back) {
		TrackGraph graph = Create.RAILWAYS.getGraph(e.level(), end(e, e.at(-1 - back, 0), Direction.EAST));
		List<CarriageContraption> contraptions = new ArrayList<>();
		List<Carriage> carriages = new ArrayList<>(List.of(carriage(e, graph, back + 2, 4, contraptions), carriage(e, graph, back + 9, 4, contraptions)));
		for (CarriageContraption contraption : contraptions) {
			contraption.removeBlocksFromWorld(e.level(), BlockPos.ZERO);
			contraption.expandBoundsAroundAxis(Axis.Y);
		}
		Train train = new Train(UUID.randomUUID(), null, graph, carriages, new ArrayList<>(List.of(3)), true, 0);
		for (int i = 0; i < carriages.size(); i++) {
			carriages.get(i).setContraption(e.level(), contraptions.get(i));
		}
		train.collectInitiallyOccupiedSignalBlocks();
		Create.RAILWAYS.addTrain(train);
		CatnipServices.NETWORK.sendToAllClients(new AddTrainPacket(train));
		return train;
	}

	/** The radius of the curve that the train of the client run takes. */
	private static final int BEND = 7;

	/** For the client run: machines that go over the edge at the floor of the up face at {@code y = 199}, and a train beside them. */
	public static void scene(ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		int up = SeamLayout.indexOf(Direction.UP);
		int last = layout.offsetX(up) + (200 - layout.centerY);
		Edge gears = new Edge(level, layout, last, 200, -4);
		motor(gears, gears.at(-4, 0), Direction.EAST, 32);
		for (int i = -3; i < 0; i++) {
			gears.set(gears.at(i, 0), axis(AllBlocks.SHAFT.getDefaultState(), Axis.X));
			gears.set(gears.at(0, i), axis(AllBlocks.SHAFT.getDefaultState(), Axis.Y));
		}
		gears.set(gears.at(0, 0), axis(AllBlocks.GEARBOX.getDefaultState(), Axis.Z));
		gears.set(gears.at(0, -4), axis(AllBlocks.LARGE_COGWHEEL.getDefaultState(), Axis.Y));
		belts(new Edge(level, layout, last, 200, 4));
		arm(new Edge(level, layout, last, 200, 7));
		Edge rails = new Edge(level, layout, last, 200, 0);
		tracks(rails, 34);
		bend(rails, BEND);
	}

	private static final int LAID = 5;

	/** The track that the player of the client run leads a curve to, and a place on that curve, in the frame of the up face. */
	public static final Vec3 LAID_TO = new Vec3(328.1, 200.5 - LAID, -7.5);
	public static final Vec3 LAID_ON = new Vec3(327.85, 197.55, -7.5);

	private static Edge laid(Level level) {
		SeamLayout layout = SeamLayout.of(level);
		return new Edge(level instanceof ServerLevel server ? server : null, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (200 - layout.centerY), 200, -8);
	}

	/** Two tracks without one between them, the first of them picked with the tracks in the hand of the player. */
	public static void pickTrack(ServerLevel level, ServerPlayer player) {
		Edge e = laid(level);
		tracks(e, LAID);
		for (int i = 1; i < LAID; i++) {
			e.set(e.at(-i, 0), Blocks.AIR.defaultBlockState());
			e.set(e.real(e.at(0, -i)), Blocks.AIR.defaultBlockState());
			for (int j = 1; j < LAID; j++) {
				e.set(e.real(e.at(-i, -j)), Blocks.AIR.defaultBlockState());
			}
		}
		ItemStack stack = AllBlocks.TRACK.asStack(64);
		TrackBlockItem.select(level, e.at(-LAID, 0), new Vec3(1.0, 0.0, 0.0), stack);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	public static int laidCurves(Level level) {
		Edge e = laid(level);
		int curves = 0;
		for (BlockPos end : new BlockPos[] {e.at(-LAID, 0), e.real(e.at(0, -LAID))}) {
			curves += level.getBlockEntity(end) instanceof TrackBlockEntity track ? track.getConnections().size() : 0;
		}
		return curves;
	}

	public static void feed(ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		Edge belts = new Edge(level, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (200 - layout.centerY), 200, 4);
		BlockEntityBehaviour.get(level, belts.at(-4, 0), DirectBeltInputBehaviour.TYPE).handleInsertion(apples(1), Direction.UP, false);
	}

	/** The train of the scene, or null as long as the tracks are not joined to one graph or their chunks are not loaded. */
	public static @Nullable Train sceneTrain(ServerLevel level) {
		SeamLayout layout = SeamLayout.of(level);
		Edge e = new Edge(level, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (200 - layout.centerY), 200, 0);
		// The glue of a carriage is an entity, and an assembly finds it only where the entities of the chunk are loaded.
		boolean loaded = level.isPositionEntityTicking(e.at(-1 - BEND, 0)) && level.isPositionEntityTicking(e.at(-14 - BEND, 0));
		return !loaded || bentEdge(e, e.at(-1 - BEND, 0), e.real(e.at(0, -1 - BEND))) == null ? null : train(e, BEND);
	}

	private static Vec3 onCube(Edge e, Vec3 pos) {
		return e.layout().cubeOffset(CubeTracks.face(e.layout(), pos), pos.x, pos.y, pos.z);
	}

	/** The way from the first bogey of a carriage to the second, on the cube. */
	private static Vec3 heading(Edge e, CarriageContraptionEntity entity) {
		double level = Math.cos(Math.toRadians(entity.pitch));
		Vec3 way = new Vec3(-Math.cos(Math.toRadians(entity.yaw)) * level, -Math.sin(Math.toRadians(entity.pitch)), -Math.sin(Math.toRadians(entity.yaw)) * level);
		int[] m = e.layout().rotation(CubeTracks.face(e.layout(), entity.position()));
		return new Vec3(m[0] * way.x + m[1] * way.y + m[2] * way.z, m[3] * way.x + m[4] * way.y + m[5] * way.z, m[6] * way.x + m[7] * way.y + m[8] * way.z);
	}

	/** Lays tracks on both faces and runs the task with a train on those of the up face. */
	/** A train that comes to the edge on straight tracks, or for a {@code radius} on tracks with a curve in place of the corner. */
	private static void withTrain(GameTestHelper helper, int z, int radius, BiConsumer<Edge, Train> task) {
		SeamTests.onEdge(helper, z, e -> {
			List<BlockPos> ground = new ArrayList<>();
			for (int i = -20 - radius; i <= -1; i++) {
				for (BlockPos pos : new BlockPos[] {e.at(i, 0), e.real(e.at(0, i))}) {
					ground.add(pos);
					e.level().setChunkForced(pos.getX() >> 4, pos.getZ() >> 4, true);
				}
			}
			tracks(e, 18 + radius);
			if (radius > 0) {
				bend(e, radius);
			}
			SeamTests.poll(helper, ground, () -> task.accept(e, train(e, radius)));
		});
	}

	/** The train goes over the edge without a jump, with a pig on its seat, and with a negative speed also back. */
	private static void trainOverTheEdge(GameTestHelper helper, int z, double speed) {
		withTrain(helper, z, 0, (e, train) -> new Ride(helper, e, train, Math.abs(speed), speed < 0.0, 1.3).start());
	}

	/** The train finds the way to a station of the next face, drives there on its own and stops. */
	private static void trainFindsStationOverTheEdge(GameTestHelper helper, int z, int radius) {
		withTrain(helper, z, radius, (e, train) -> {
			BlockPos track = e.real(e.at(0, -15 - radius));
			BlockPos block = track.relative(e.east(Direction.NORTH), 2);
			e.set(block, AllBlocks.TRACK_STATION.getDefaultState());
			BlockEntity station = e.level().getBlockEntity(block);
			CompoundTag tag = station.saveWithFullMetadata(e.level().registryAccess());
			tag.put("TargetTrack", NbtUtils.writeBlockPos(track.subtract(block)));
			// A train stops at the side of the station that it comes from.
			tag.putBoolean("TargetDirection", e.east(Direction.DOWN).getAxisDirection() == Direction.AxisDirection.NEGATIVE);
			station.loadWithComponents(tag, e.level().registryAccess());
			helper.runAfterDelay(20, () -> {
				GlobalStation target = ((StationBlockEntity) station).getStation();
				helper.assertTrue(target != null, "the station is on no track");
				var path = train.navigation.findPathTo(target, -1.0);
				helper.assertTrue(path != null, "the train finds no way to the station");
				helper.assertTrue(path.distance > 10.0 && path.distance < 25.0 + 2 * radius, "the way to the station is " + path.distance + " blocks long");
				train.navigation.startNavigation(path);
				helper.succeedWhen(() -> {
					helper.assertTrue(train.getCurrentStation() == target && !train.derailed, "the train is not at the station but "
						+ train.navigation.distanceToDestination + " blocks before it, derailed " + train.derailed);
					Create.RAILWAYS.removeTrain(train.id);
				});
			});
		});
	}

	private static final class Ride {
		private final GameTestHelper helper;
		private final Edge edge;
		private final Train train;
		private final double speed;
		private final boolean andBack;
		/** The longest way in one tick. The body is over the track, so it swings around a sharp corner faster than the train drives. */
		private final double step;
		private final Vec3[] places = new Vec3[2];
		private final Vec3[] headings = new Vec3[2];
		private Pig pig;
		private Vec3 lastSeat;
		private int ticks;
		private boolean backing;

		private Ride(GameTestHelper helper, Edge edge, Train train, double speed, boolean andBack, double step) {
			this.helper = helper;
			this.edge = edge;
			this.train = train;
			this.speed = speed;
			this.andBack = andBack;
			this.step = step;
		}

		private void start() {
			this.helper.runAfterDelay(1, this::tick);
		}

		private void fail(String what) {
			Create.RAILWAYS.removeTrain(this.train.id);
			this.helper.fail(what + " after " + this.ticks + " ticks" + (this.backing ? " and on the way back" : ""));
		}

		private void tick() {
			this.ticks++;
			if (this.train.derailed) {
				this.fail("the train derailed");
			}
			int face = -1;
			boolean together = true;
			for (int i = 0; i < 2; i++) {
				CarriageContraptionEntity entity = this.train.carriages.get(i).anyAvailableEntity();
				if (entity == null || !entity.isAlive()) {
					if (this.ticks > 40) {
						this.fail("carriage " + i + " is gone ");
					}
					this.helper.runAfterDelay(1, this::tick);
					return;
				}
				if (i == 0 && this.pig == null) {
					this.pig = EntityType.PIG.create(this.edge.level());
					this.pig.setPos(entity.position());
					this.edge.level().addFreshEntity(this.pig);
					entity.addSittingPassenger(this.pig, 0);
				}
				// The middle of the body, two blocks over the first bogey.
				Vec3 place = onCube(this.edge, entity.toGlobalVector(new Vec3(0.5, 2.5, 0.5), 1.0F));
				Vec3 heading = heading(this.edge, entity);
				if (this.places[i] != null) {
					double moved = place.distanceTo(this.places[i]);
					double turned = Math.toDegrees(Math.acos(Math.min(1.0, heading.dot(this.headings[i]))));
					if (moved > this.step || turned > 25.0) {
						this.fail("carriage " + i + " jumped " + moved + " blocks and " + turned + " degrees at " + entity.position());
					}
				}
				this.places[i] = place;
				this.headings[i] = heading;
				int here = CubeTracks.face(this.edge.layout(), entity.position());
				together &= Math.abs(entity.pitch) < 0.1F && (face < 0 || here == face);
				face = here;
			}
			if (this.pig.getVehicle() != this.train.carriages.getFirst().anyAvailableEntity()) {
				this.fail("the pig fell off");
			}
			Vec3 seat = onCube(this.edge, this.pig.position());
			// The carriage sets its riders to their seats in its own tick, and not at the start of the ride.
			if (this.ticks > 5 && seat.distanceTo(this.places[0]) > 3.0) {
				this.fail("the pig is not on its seat but at " + this.pig.position());
			}
			if (this.ticks > 5 && seat.distanceTo(this.lastSeat) > this.step) {
				this.fail("the pig jumped " + seat.distanceTo(this.lastSeat) + " blocks at " + this.pig.position());
			}
			this.lastSeat = seat;
			boolean start = face == CubeTracks.face(this.edge.layout(), Vec3.atCenterOf(this.edge.at(-3, 0)));
			if (together && this.ticks > 20 && start == this.backing) {
				if (this.andBack && !this.backing) {
					this.backing = true;
				} else {
					Create.RAILWAYS.removeTrain(this.train.id);
					this.helper.succeed();
					return;
				}
			}
			this.train.speed = this.backing ? -this.speed : this.speed;
			this.helper.runAfterDelay(1, this::tick);
		}
	}
}

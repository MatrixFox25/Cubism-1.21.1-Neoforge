package dev.cubism.neoforge.test;

import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.seam.SeamInteraction;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.collections.ModdedItems;
import org.patryk3211.powergrid.electricity.base.DirectionalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IElectric;
import org.patryk3211.powergrid.electricity.creative.CreativeSourceBlockEntity;
import org.patryk3211.powergrid.electricity.gauge.GaugeBlockEntity;
import org.patryk3211.powergrid.electricity.light.string.StringLightCordEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntityEndpoint;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.patryk3211.powergrid.electricity.wire.WireItem;
import org.patryk3211.powergrid.electricity.wire.powercord.CordEntity;
import org.patryk3211.powergrid.electricity.wire.powercord.SocketEndpoint;
import org.patryk3211.powergrid.network.packets.BlockWireCutC2SPacket;

/** The wires of Create: Power Grid between the up and the east face. */
public final class PowerGridTestCases {
	private static final float VOLTS = 12.0F;

	private PowerGridTestCases() {}

	static Collection<TestFunction> all() {
		return List.of(
			CreateTestCases.test("wireHangsOverTheEdge", PowerGridTestCases::wireHangsOverTheEdge),
			CreateTestCases.test("wireHangsOverEveryEdge", PowerGridTestCases::wireHangsOverEveryEdge),
			CreateTestCases.test("wireFollowsBlocksOverTheEdge", PowerGridTestCases::wireFollowsBlocksOverTheEdge),
			CreateTestCases.test("wireAlongBlocksLosesItsStartOverTheEdge", PowerGridTestCases::wireAlongBlocksLosesItsStart),
			CreateTestCases.test("cordHangsOverTheEdge", helper -> cordOverTheEdge(helper, -300, false)),
			CreateTestCases.test("stringLightsHangOverTheEdge", helper -> cordOverTheEdge(helper, -310, true)),
			CreateTestCases.test("cordStrandsReachOverTheEdge", PowerGridTestCases::cordStrandsReachOverTheEdge),
			CreateTestCases.test("bareWireShocksOverTheEdge", PowerGridTestCases::bareWireShocksOverTheEdge)
		);
	}

	private static void ground(Edge e) {
		for (int i = -8; i <= -1; i++) {
			for (int k = -2; k <= 2; k++) {
				e.set(e.at(i, -1).south(k), CreateTestCases.IRON);
				e.set(e.real(e.at(-1, i).south(k)), CreateTestCases.IRON);
			}
		}
	}

	private static Vec3 onCube(SeamLayout layout, Vec3 pos) {
		return layout.cubeOffset(layout.faceIndexAt((int) Math.floor(pos.x)), pos.x, pos.y, pos.z);
	}

	private static double apart(Edge e, Vec3 a, Vec3 b) {
		return onCube(e.layout(), a).distanceTo(onCube(e.layout(), b));
	}

	private static Vec3 terminal(Edge e, BlockPos pos, int terminal) {
		return IElectric.getTerminalPos(e.level(), pos, terminal);
	}

	/** A click as the game makes it. What counts is the clicked place, and not where the player looks from. */
	private static void click(Edge e, FakePlayer player, BlockPos pos, Vec3 target, Direction side) {
		player.setPos(target.add(0.0, 1.0, 0.0));
		player.gameMode.useItemOn(player, e.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(target, side, pos, false));
	}

	private static void click(Edge e, FakePlayer player, BlockPos pos, int terminal) {
		Vec3 target = terminal(e, pos, terminal);
		click(e, player, pos, target, Direction.UP);
	}

	private static void clickTop(Edge e, FakePlayer player, BlockPos pos) {
		Vec3 target = Vec3.atBottomCenterOf(pos).add(0.0, 1.0, 0.0);
		click(e, player, pos, target, Direction.UP);
	}

	private static FakePlayer player(Edge e, ItemStack stack) {
		FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	private static BlockPos source(Edge e, int i) {
		BlockPos pos = e.at(i, 0);
		e.set(pos, ModdedBlocks.CREATIVE_VOLTAGE_SOURCE.getDefaultState());
		((CreativeSourceBlockEntity) e.level().getBlockEntity(pos)).setValue(VOLTS);
		return pos;
	}

	private static BlockPos meter(Edge e, int j) {
		BlockPos pos = e.real(e.at(0, j));
		e.set(pos, ModdedBlocks.VOLTAGE_METER.getDefaultState());
		return pos;
	}

	private static void reads(GameTestHelper helper, Edge e, BlockPos meter, double volts) {
		float value = Math.abs(((GaugeBlockEntity) e.level().getBlockEntity(meter)).getValue());
		helper.assertTrue(Math.abs(value - volts) < 0.1, "the meter over the edge reads " + value + " V, not " + volts);
	}

	private static <T extends Entity> List<T> near(Edge e, Class<T> type) {
		List<T> found = new ArrayList<>(e.level().getEntitiesOfClass(type, new AABB(e.at(0, 0)).inflate(7.0)));
		BlockPos east = e.real(e.at(0, -1));
		found.addAll(e.level().getEntitiesOfClass(type, new AABB(east).inflate(7.0)));
		return found.stream().distinct().toList();
	}

	private static void withinWedge(GameTestHelper helper, Edge e, Entity wire) {
		SeamLayout layout = e.layout();
		double past = layout.pastWedge(layout.faceIndexAt(wire.blockPosition().getX()), wire.getX(), wire.getY(), wire.getZ());
		helper.assertTrue(past <= 0.0, wire + " is " + past + " past the wedge of its face");
	}

	/** Saves a wire and loads it again, as when its chunk unloads. */
	private static Entity reload(Edge e, Entity wire) {
		CompoundTag tag = new CompoundTag();
		wire.save(tag);
		wire.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
		return EntityType.loadEntityRecursive(tag, e.level(), loaded -> {
			e.level().addFreshEntity(loaded);
			return loaded;
		});
	}

	private static void wireHangsOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -210, e -> {
			ground(e);
			BlockPos source = source(e, -3);
			BlockPos meter = meter(e, -2);
			FakePlayer player = player(e, ModdedItems.WIRE.asStack(64));
			double length = 0.0;
			for (int terminal = 0; terminal < 2; terminal++) {
				click(e, player, source, terminal);
				Vec3 target = terminal(e, meter, terminal);
				click(e, player, meter, terminal);
				int had = 64 - (int) length;
				double distance = apart(e, terminal(e, source, terminal), target);
				int cost = Math.max((int) Math.round(distance * 0.5), 1);
				helper.assertTrue(player.getMainHandItem().getCount() == had - cost, "the wire of " + distance + " blocks took " + (had - player.getMainHandItem().getCount()));
				length += cost;
			}
			List<HangingWireEntity> wires = near(e, HangingWireEntity.class);
			helper.assertTrue(wires.size() == 2, "the wires are " + wires);
			for (HangingWireEntity wire : wires) {
				withinWedge(helper, e, wire);
				int terminal = ((BlockWireEndpoint) wire.getEndpoint1()).getTerminal();
				boolean fromSource = ((BlockWireEndpoint) wire.getEndpoint1()).getPos().equals(source);
				int other = ((BlockWireEndpoint) wire.getEndpoint2()).getTerminal();
				helper.assertTrue(apart(e, wire.terminalPos1, terminal(e, fromSource ? source : meter, terminal)) < 1.0E-3
					&& apart(e, wire.terminalPos2, terminal(e, fromSource ? meter : source, other)) < 1.0E-3, "the wire ends at " + wire.terminalPos1 + " and " + wire.terminalPos2);
			}
			helper.runAfterDelay(20, () -> {
				reads(helper, e, meter, VOLTS);
				wires.forEach(wire -> reload(e, wire));
				helper.runAfterDelay(20, () -> {
					reads(helper, e, meter, VOLTS);
					List<HangingWireEntity> loaded = near(e, HangingWireEntity.class);
					helper.assertTrue(loaded.size() == 2 && loaded.stream().allMatch(wire -> wire.curveParams != null && wire.terminalPos1.distanceTo(wire.terminalPos2) < 6.0),
						"after loading the wires are " + loaded);
					// Without the block at one end, a wire falls down as items.
					e.level().destroyBlock(source, false);
					helper.runAfterDelay(5, () -> {
						helper.assertTrue(near(e, HangingWireEntity.class).isEmpty(), "a wire stays without its source");
						int items = near(e, ItemEntity.class).stream().map(ItemEntity::getItem).filter(ModdedItems.WIRE::isIn).mapToInt(ItemStack::getCount).sum();
						helper.assertTrue(items == 64 - player.getMainHandItem().getCount(), "the wires dropped " + items + " items");
						helper.succeed();
					});
				});
			});
		});
	}

	private static BlockState connector() {
		return ModdedBlocks.WIRE_CONNECTOR.getDefaultState().setValue(DirectionalElectricBlock.FACING, Direction.DOWN);
	}

	/** Between every two faces that meet, from either one, with the ends at very different distances from the edge. */
	private static void wireHangsOverEveryEdge(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		int y = 200;
		int along = 25;
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			for (Direction out : Direction.Plane.HORIZONTAL) {
				Vec3 way = Vec3.atLowerCornerOf(out.getNormal());
				int next = 0;
				while (!layout.sharesSeam(face, next) || SeamInteraction.rotate(layout.motion(face, next), way).y < 0.5) {
					next++;
				}
				int[] m = layout.motion(face, next);
				Direction back = SeamInteraction.rotate(m, Direction.UP);
				Direction thereSide = SeamInteraction.rotate(m, out.getClockWise());
				for (int[] inward : new int[][] {{1, 14}, {14, 1}, {5, 5}}) {
					BlockPos from = new BlockPos(layout.offsetX(face), y, 0).relative(out, y - layout.centerY - inward[0]).relative(out.getClockWise(), along);
					BlockPos to = new BlockPos(layout.offsetX(next), y, 0).relative(back, y - layout.centerY - inward[1]).relative(thereSide, along);
					level.getChunk(from);
					level.getChunk(to);
					level.setBlock(from, connector(), 3);
					level.setBlock(to, connector(), 3);
					HangingWireEntity wire = HangingWireEntity.create(level, new BlockWireEndpoint(from, 0), new BlockWireEndpoint(to, 0), ModdedItems.WIRE.asStack(8), null);
					String where = "the wire from face " + SeamLayout.FACES[face] + " to " + SeamLayout.FACES[next];
					double length = onCube(layout, Vec3.atCenterOf(from)).distanceTo(onCube(layout, Vec3.atCenterOf(to)));
					double ends = wire.terminalPos1.distanceTo(wire.terminalPos2);
					helper.assertTrue(Math.abs(ends - length) < 1.0E-3, where + " is " + ends + " long, not " + length);
					int region = SeamInteraction.regionFace(layout, wire.getX(), wire.getZ());
					helper.assertTrue(layout.pastWedge(region, wire.getX(), wire.getY(), wire.getZ()) <= 0.0, where + " is past the wedge at " + wire.position());
					helper.assertTrue(wire.curveParams.valid, where + " does not hang");
					wire.discard();
					level.removeBlock(from, false);
					level.removeBlock(to, false);
				}
			}
		}
		helper.succeed();
	}

	private static Vec3 end(BlockWireEntity wire) {
		Vec3 pos = wire.position();
		for (BlockWireEntity.Point segment : wire.segments) {
			pos = pos.add(segment.vector());
		}
		return pos;
	}

	/** Lays a wire from the source to the meter, with a click on the ground of each face between them. */
	private static void layAlongBlocks(Edge e, FakePlayer player, BlockPos source, BlockPos meter, int terminal) {
		click(e, player, source, terminal);
		clickTop(e, player, e.at(-2, -1).south(terminal == 0 ? 1 : -1));
		clickTop(e, player, e.real(e.at(-1, -2).south(terminal == 0 ? 1 : -1)));
		click(e, player, meter, terminal);
	}

	private static void wireFollowsBlocksOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, -280, e -> {
			ground(e);
			BlockPos source = source(e, -4);
			BlockPos meter = meter(e, -4);
			FakePlayer player = player(e, ModdedItems.WIRE.asStack(64));
			layAlongBlocks(e, player, source, meter, 0);
			List<BlockWireEntity> wires = near(e, BlockWireEntity.class);
			helper.assertTrue(wires.size() == 1, "the wires are " + wires);
			BlockWireEntity wire = wires.getFirst();
			helper.assertTrue(apart(e, end(wire), terminal(e, meter, 0)) < 0.2, "the wire ends at " + end(wire) + ", with " + wire.getEndpoint2());
			outsideGround(helper, e, wire);
			click(e, player, source, 1);
			click(e, player, meter, 1);
			helper.runAfterDelay(20, () -> {
				reads(helper, e, meter, VOLTS);
				cutOverTheEdge(helper, e, player, wire, meter);
			});
		});
	}

	/** On its whole way the wire is beside the ground, on neither face inside it. */
	private static void outsideGround(GameTestHelper helper, Edge e, BlockWireEntity wire) {
		Vec3 pos = wire.position();
		for (BlockWireEntity.Point segment : wire.segments) {
			for (int i = 0; i < segment.gridLength; i++) {
				pos = pos.relative(segment.direction, 1.0 / 16.0);
				BlockPos at = e.real(BlockPos.containing(pos));
				helper.assertTrue(!e.level().getBlockState(at).is(CreateTestCases.IRON.getBlock()), "the wire goes through the ground at " + at);
			}
		}
	}

	private static void cutOverTheEdge(GameTestHelper helper, Edge e, FakePlayer player, BlockWireEntity wire, BlockPos meter) {
		// The last piece that lies well past the edge.
		int last = wire.segments.size() - 1;
		while (wire.segments.get(last).gridLength < 16) {
			last--;
		}
		Vec3 cut = wire.position();
		for (int i = 0; i < last; i++) {
			cut = cut.add(wire.segments.get(i).vector());
		}
		cut = cut.relative(wire.segments.get(last).direction, 10.0 / 16.0);
		Vec3 end = end(wire);
		// A cut counts an item for every block, more than the wire cost, and leaves no second wire when they run out.
		wire.setItem(wire.getItem(), 32);
		new BlockWireCutC2SPacket(wire, last, 6, last, 10).handle(player);
		List<BlockWireEntity> parts = near(e, BlockWireEntity.class);
		helper.assertTrue(parts.size() == 2, "after the cut the wires are " + parts);
		BlockWireEntity second = parts.stream().filter(part -> part != wire).findFirst().orElseThrow();
		withinWedge(helper, e, second);
		helper.assertTrue(e.layout().faceIndexAt(second.blockPosition().getX()) == e.layout().faceIndexAt(meter.getX()), "the cut off wire is at " + second.position());
		helper.assertTrue(apart(e, second.position(), cut) < 0.01 && apart(e, end(second), end) < 0.01, "the cut off wire goes from " + second.position() + " to " + end(second));
		helper.runAfterDelay(10, () -> {
			reads(helper, e, meter, 0.0);
			// The ends lead to each other again, over the frames of both faces.
			var result = WireItem.connect(e.level(), ModdedItems.WIRE.asStack(16), player,
				new BlockWireEntityEndpoint(wire, true),
				new BlockWireEntityEndpoint(second.flip(), true));
			helper.assertTrue(result.getResult().consumesAction(), "the two wires do not join");
			List<BlockWireEntity> joined = near(e, BlockWireEntity.class);
			helper.assertTrue(joined.size() == 1 && apart(e, end(joined.getFirst()), end) < 0.2, "the joined wires are " + joined + ", the first ends at " + end(joined.getFirst()));
			reload(e, joined.getFirst());
			helper.runAfterDelay(20, () -> {
				reads(helper, e, meter, VOLTS);
				helper.succeed();
			});
		});
	}

	private static void wireAlongBlocksLosesItsStart(GameTestHelper helper) {
		SeamTests.onEdge(helper, -290, e -> {
			ground(e);
			// From beside the edge the first piece of the wire already goes past it.
			BlockPos from = e.at(0, 0);
			e.set(from, connector());
			BlockPos meter = meter(e, -5);
			BlockWireEntity wire = BlockWireEntity.create(e.level(), new BlockWireEndpoint(from, 0), ModdedItems.WIRE.asStack(6),
				new ArrayList<>(List.of(new BlockWireEntity.Point(Direction.DOWN, 64), new BlockWireEntity.Point(Direction.SOUTH, 16))));
			wire.setEndpoint2(new BlockWireEndpoint(meter, 0));
			e.level().addFreshEntity(wire);
			Vec3 end = end(wire);
			Vec3 second = wire.position().add(wire.segments.getFirst().vector());
			e.level().destroyBlock(from, false);
			helper.runAfterDelay(5, () -> {
				List<BlockWireEntity> left = near(e, BlockWireEntity.class);
				helper.assertTrue(left.size() == 1, "what is left of the wire is " + left);
				withinWedge(helper, e, left.getFirst());
				helper.assertTrue(apart(e, left.getFirst().position(), end) < 0.01 && apart(e, end(left.getFirst()), second) < 0.01,
					"the rest of the wire goes from " + left.getFirst().position() + " to " + end(left.getFirst()));
				helper.assertTrue(new BlockWireEndpoint(meter, 0).equals(left.getFirst().getEndpoint1()), "the rest of the wire starts at " + left.getFirst().getEndpoint1());
				helper.succeed();
			});
		});
	}

	private static void cordOverTheEdge(GameTestHelper helper, int z, boolean lights) {
		SeamTests.onEdge(helper, z, e -> {
			ground(e);
			BlockPos source = source(e, -6);
			BlockPos meter = meter(e, -6);
			BlockState socket = ModdedBlocks.SOCKET.getDefaultState().setValue(DirectionalElectricBlock.FACING, Direction.DOWN);
			BlockPos up = e.at(-2, 3);
			BlockPos east = e.real(e.at(3, -2));
			e.set(up, socket);
			e.set(east, socket);
			FakePlayer wires = player(e, ModdedItems.WIRE.asStack(64));
			FakePlayer player = player(e, (lights ? ModdedItems.STRING_LIGHT_CORD : ModdedItems.CORD).asStack(64));
			for (BlockPos pos : new BlockPos[] {up, east}) {
				Vec3 target = Vec3.atBottomCenterOf(pos).add(0.0, 3.0 / 16.0, 0.0);
				click(e, player, pos, target, Direction.UP);
			}
			List<CordEntity> cords = near(e, CordEntity.class);
			helper.assertTrue(cords.size() == 1 && cords.getFirst() instanceof StringLightCordEntity == lights, "the cords are " + cords);
			CordEntity cord = cords.getFirst();
			withinWedge(helper, e, cord);
			double length = apart(e, new SocketEndpoint(up).getExactPosition(e.level()), new SocketEndpoint(east).getExactPosition(e.level()));
			helper.assertTrue(Math.abs(cord.terminalPos1.distanceTo(cord.terminalPos2) - length) < 1.0E-3, "the cord is not " + length + " long");
			for (int terminal = 0; terminal < 2; terminal++) {
				click(e, wires, source, terminal);
				click(e, wires, up, terminal);
				click(e, wires, east, terminal);
				click(e, wires, meter, terminal);
			}
			helper.runAfterDelay(20, () -> {
				reads(helper, e, meter, VOLTS);
				Entity loaded = reload(e, cord);
				helper.runAfterDelay(20, () -> {
					reads(helper, e, meter, VOLTS);
					if (lights) {
						StringLightCordEntity string = (StringLightCordEntity) loaded;
						string.setLightBlocks(ModdedBlocks.STRING_LIGHT_BLOCK.getDefaultState());
						helper.assertTrue(lit(e, true) > 0 && lit(e, false) > 0, "the string of lights lights " + lit(e, true) + " blocks of the up face and " + lit(e, false) + " of the east face");
						loaded.kill();
						helper.assertTrue(lit(e, true) + lit(e, false) == 0, "the string of lights leaves " + lit(e, true) + " and " + lit(e, false) + " lights behind");
						helper.succeed();
						return;
					}
					e.level().destroyBlock(east, false);
					helper.assertTrue(loaded.isRemoved(), "the cord stays without its socket");
					helper.succeed();
				});
			});
		});
	}

	/** The lights in the air of one face beside the edge. */
	private static int lit(Edge e, boolean up) {
		int lit = 0;
		for (int i = -4; i <= 4; i++) {
			for (int j = -4; j <= 4; j++) {
				BlockPos pos = e.at(i, j);
				if (e.real(pos).equals(pos) == up && ModdedBlocks.STRING_LIGHT_BLOCK.has(e.level().getBlockState(e.real(pos)))) {
					lit++;
				}
			}
		}
		return lit;
	}

	/** One strand of a cord goes to a connector on each side of the edge, and the other end is a socket. */
	private static void cordStrandsReachOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 190, e -> {
			ground(e);
			BlockPos up = e.at(-1, 0);
			BlockPos east = e.real(e.at(0, -1));
			e.set(up, connector());
			e.set(east, connector());
			BlockPos socket = e.at(-5, 0);
			e.set(socket, ModdedBlocks.SOCKET.getDefaultState().setValue(DirectionalElectricBlock.FACING, Direction.DOWN));
			FakePlayer player = player(e, ModdedItems.CORD.asStack(64));
			click(e, player, up, 0);
			click(e, player, east, 0);
			Vec3 target = Vec3.atBottomCenterOf(socket).add(0.0, 3.0 / 16.0, 0.0);
			click(e, player, socket, target, Direction.UP);
			List<CordEntity> cords = near(e, CordEntity.class);
			helper.assertTrue(cords.size() == 1, "the cords are " + cords);
			Vec3 middle = onCube(e.layout(), terminal(e, up, 0)).add(onCube(e.layout(), terminal(e, east, 0))).scale(0.5);
			double off = List.of(cords.getFirst().terminalPos1, cords.getFirst().terminalPos2).stream().map(pos -> onCube(e.layout(), pos).distanceTo(middle))
				.min(Comparator.naturalOrder()).orElseThrow();
			helper.assertTrue(off < 1.0E-3, "the cord ends " + off + " from the middle of its strands");
			helper.succeed();
		});
	}

	private static void bareWireShocksOverTheEdge(GameTestHelper helper) {
		SeamTests.onEdge(helper, 240, e -> {
			ground(e);
			BlockPos source = e.at(-4, 0);
			e.set(source, ModdedBlocks.CREATIVE_VOLTAGE_SOURCE.getDefaultState());
			((CreativeSourceBlockEntity) e.level().getBlockEntity(source)).setValue(2000.0F);
			FakePlayer player = player(e, ModdedItems.WIRE.asStack(64));
			for (int terminal = 0; terminal < 2; terminal++) {
				BlockPos far = e.real(e.at(4, -2).south(terminal));
				e.set(far, connector());
				click(e, player, source, terminal);
				click(e, player, far, 0);
			}
			List<HangingWireEntity> wires = near(e, HangingWireEntity.class);
			helper.assertTrue(wires.size() == 2, "the wires are " + wires);
			// The pig of the east face goes to where both wires are past the edge, and both are in the frame of the up face.
			Vec3 middle = Vec3.ZERO;
			for (HangingWireEntity wire : wires) {
				helper.assertTrue(e.layout().faceIndexAt(wire.blockPosition().getX()) == e.layout().faceIndexAt(source.getX()), "the wire is not in the frame of the up face");
				double at = wire.curveParams.getCurveSpan() * (wire.curveParams.getNormal().x > 0.0 ? 0.2 : -0.2);
				middle = middle.add(wire.position().add(wire.curveParams.getNormal().scale(at)).add(0.0, wire.curveParams.apply(at), 0.0).scale(0.5));
			}
			Pig pig = EntityType.PIG.create(e.level());
			pig.setNoAi(true);
			pig.setNoGravity(true);
			Vec3 place = SeamInteraction.move(e.layout().motionBetween(source.getX(), e.real(e.at(4, -2)).getX()), middle.subtract(pig.getBbHeight() / 2.0, 0.0, 0.0));
			pig.moveTo(place.x, place.y, place.z);
			e.level().addFreshEntity(pig);
			helper.assertTrue(e.layout().faceIndexAt(pig.blockPosition().getX()) != e.layout().faceIndexAt(source.getX()), "the pig is on the up face");
			withinWedge(helper, e, pig);
			helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "the pig between the wires on the east face is not hurt"));
		});
	}

	private static Edge scene(ServerLevel level, int z) {
		SeamLayout layout = SeamLayout.of(level);
		return new Edge(level, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (200 - layout.centerY), 200, z);
	}

	/** For the client run: two hanging wires, two wires along the ground, a string of lights, and two connectors for the player. */
	public static void scene(ServerLevel level) {
		for (int z : new int[] {2, 3}) {
			Edge hanging = scene(level, z);
			BlockPos up = hanging.at(-3, 4);
			BlockPos east = hanging.real(hanging.at(4, -3));
			hanging.set(up, connector());
			hanging.set(east, connector());
			FakePlayer player = player(hanging, ModdedItems.WIRE.asStack(64));
			click(hanging, player, up, 0);
			click(hanging, player, east, 0);
		}
		Edge along = scene(level, -3);
		BlockPos source = source(along, -4);
		BlockPos meter = meter(along, -4);
		for (int terminal = 0; terminal < 2; terminal++) {
			layAlongBlocks(along, player(along, ModdedItems.WIRE.asStack(64)), source, meter, terminal);
		}
		Edge lights = scene(level, 7);
		BlockPos up = lights.at(-3, 3);
		BlockPos east = lights.real(lights.at(3, -3));
		source = source(lights, -5);
		((CreativeSourceBlockEntity) level.getBlockEntity(source)).setValue(120.0F);
		FakePlayer wires = player(lights, ModdedItems.WIRE.asStack(64));
		FakePlayer cord = player(lights, ModdedItems.STRING_LIGHT_CORD.asStack(64));
		for (BlockPos pos : new BlockPos[] {up, east}) {
			lights.set(pos, ModdedBlocks.SOCKET.getDefaultState().setValue(DirectionalElectricBlock.FACING, Direction.DOWN));
			Vec3 target = Vec3.atBottomCenterOf(pos).add(0.0, 3.0 / 16.0, 0.0);
			click(lights, cord, pos, target, Direction.UP);
		}
		for (int terminal = 0; terminal < 2; terminal++) {
			click(lights, wires, source, terminal);
			click(lights, wires, up, terminal);
		}
		Edge own = scene(level, -8);
		own.set(own.at(-1, 1), connector());
		own.set(own.real(own.at(1, -1)), connector());
	}
}

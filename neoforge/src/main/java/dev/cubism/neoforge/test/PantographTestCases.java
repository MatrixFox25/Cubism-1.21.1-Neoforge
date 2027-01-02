package dev.cubism.neoforge.test;

import de.mrjulsen.paw.block.CantileverBlock;
import de.mrjulsen.paw.block.InsulatorBlock;
import de.mrjulsen.paw.block.abstractions.AbstractRotatableBlock;
import de.mrjulsen.paw.block.property.EInsulatorType;
import de.mrjulsen.paw.blockentity.CantileverBlockEntity;
import de.mrjulsen.paw.components.WireConnectionDataComponent;
import de.mrjulsen.paw.components.WireSubtypeComponent;
import de.mrjulsen.paw.data.WireHitResult;
import de.mrjulsen.paw.registry.ModBlocks;
import de.mrjulsen.paw.registry.ModItems;
import de.mrjulsen.paw.registry.ModWireRegistry;
import de.mrjulsen.wires.WiresApi;
import de.mrjulsen.wires.graph.NewWireCollision;
import de.mrjulsen.wires.graph.NewWireCollision.WireBlockCollision;
import de.mrjulsen.wires.graph.WireEdge;
import de.mrjulsen.wires.graph.WireGraph;
import de.mrjulsen.wires.graph.WireGraphManager;
import de.mrjulsen.wires.graph.registry.DLStaticRegistryObject;
import de.mrjulsen.wires.item.IPawWireItemBase;
import de.mrjulsen.wires.network.WireId;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import org.joml.Vector3d;

/** The wires of Pantographs & Wires between the up and the east face. */
final class PantographTestCases {
	/** The ends are this far over the corner of the two faces, so that a wire does not go through the cube. */
	static final int OVER = 6;

	private PantographTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("pantographWireGoesOverTheEdge", PantographTestCases::wire),
			CreateTestCases.test("pantographCatenaryGoesOverTheEdge", PantographTestCases::catenary),
			CreateTestCases.test("pantographWireHoldsAnInsulatorOverTheEdge", PantographTestCases::insulator),
			CreateTestCases.test("pantographCantileverIsInReachOverTheEdge", PantographTestCases::reach),
			CreateTestCases.test("pantographWireHasItsLimitOverTheEdge", PantographTestCases::limit)
		);
	}

	/** The fields of the mod for these have a type of a library that it brings along. */
	@SuppressWarnings("unchecked")
	private static DataComponentType<Object> component(String name) {
		return (DataComponentType<Object>) BuiltInRegistries.DATA_COMPONENT_TYPE.get(ResourceLocation.fromNamespaceAndPath("pantographsandwires", name));
	}

	static ItemStack coil(DLStaticRegistryObject<? extends IPawWireItemBase> wire) {
		ItemStack coil = ModItems.WIRE.asStack();
		coil.set(component("wire_subtype"), new WireSubtypeComponent(Optional.of(wire.id())));
		return coil;
	}

	static ItemStack powerWire() {
		return coil(ModWireRegistry.ENERGY_WIRE_ITEM_SUBTYPE);
	}

	static ItemStack catenaryWire() {
		return coil(ModWireRegistry.CATENARY_WIRE_ITEM_SUBTYPE);
	}

	static void insulators(Edge e, BlockPos up, BlockPos east) {
		BlockState insulator = ModBlocks.INSULATOR_BROWN.getDefaultState().setValue(InsulatorBlock.HALF, Half.TOP);
		for (BlockPos pos : List.of(up, east)) {
			e.set(pos.below(), CreateTestCases.IRON);
			e.set(pos, insulator);
		}
	}

	/** The arms of the cantilevers are along the edge, so that the wires between them go over it. */
	static void cantilevers(Edge e, BlockPos up, BlockPos east) {
		cantilever(e, up, Direction.SOUTH);
		cantilever(e, east, e.east(Direction.SOUTH));
	}

	private static void cantilever(Edge e, BlockPos pos, Direction facing) {
		e.set(pos.relative(facing.getOpposite()), CreateTestCases.IRON);
		e.set(pos, ModBlocks.CANTILEVERS.get(EInsulatorType.BROWN).getDefaultState().setValue(CantileverBlock.FACING, facing).setValue(AbstractRotatableBlock.ROTATION, 1));
		// The item gives the cantilever its first arm.
		((CantileverBlockEntity) e.level().getBlockEntity(pos)).getSubCantileverSettings().add(CantileverBlockEntity.SubCantileverSetting.EMPTY);
	}

	static void link(Edge e, FakePlayer player, BlockPos up, BlockPos east) {
		AddonTests.click(e, player, up, Direction.UP);
		AddonTests.click(e, player, east, Direction.UP);
	}

	/** What the client run shows: a wire, and a catenary beside it. */
	static void wires(Edge e) {
		BlockPos up = e.at(-4, OVER);
		BlockPos east = e.real(e.at(OVER, -4));
		insulators(e, up, east);
		link(e, AddonTests.player(e, powerWire()), up, east);
		// The lower wire hangs under its ends.
		up = up.above(2).north(3);
		east = e.real(e.at(OVER + 2, -4)).north(3);
		cantilevers(e, up, east);
		link(e, AddonTests.player(e, catenaryWire()), up, east);
	}

	private static WireGraph graph(Edge e) {
		return WireGraphManager.get(e.level(), WiresApi.PAW_CATENARY_WIRES);
	}

	private static List<WireEdge> wires(WireGraph graph, BlockPos end) {
		return graph.getEdges().stream().filter(wire -> at(graph, wire.getNodeAId(), end) || at(graph, wire.getNodeBId(), end)).toList();
	}

	private static boolean at(WireGraph graph, UUID node, BlockPos end) {
		Vector3d pos = graph.getNode(node).getPos();
		return BlockPos.containing(pos.x, pos.y, pos.z).equals(end);
	}

	private static Vec3 vec(Vector3d pos) {
		return new Vec3(pos.x, pos.y, pos.z);
	}

	/** One wire goes from one block to the other in the frame of the up face, and is known in each of its blocks on both faces. */
	private static NewWireCollision hangs(GameTestHelper helper, Edge e, WireGraph graph, BlockPos up, BlockPos east, String name, String when) {
		List<WireEdge> wires = wires(graph, up);
		helper.assertTrue(wires.size() == 1 && wires(graph, east).size() == 1, when + " there are " + wires.size() + " wires");
		NewWireCollision wire = graph.getCollisionById(wires.getFirst().getId()).orElseThrow();
		Vector3d[] points = wire.getWirePointsOf(name).vertices();
		Vec3 end = AcrossEdges.shown(e.level(), Vec3.atCenterOf(east), Vec3.atCenterOf(up));
		double reach = name.equals("main") ? 1.0 : 4.0;
		helper.assertTrue(vec(points[0]).distanceTo(Vec3.atCenterOf(up)) < reach && vec(points[points.length - 1]).distanceTo(end) < reach,
			when + " the wire goes from " + points[0] + " to " + points[points.length - 1] + ", not to " + end);
		int there = 0;
		for (BlockPos pos : wire.blocksIn()) {
			helper.assertTrue(e.real(pos).equals(pos), when + " the wire is in " + pos + ", which is a block of another face");
			there += AcrossEdges.motion(e.level(), pos, up) == null ? 0 : 1;
			BlockPos shown = AcrossEdges.shown(e.level(), pos, up);
			helper.assertTrue(graph.getCollisionsInBlock(pos).contains(wire) && graph.getCollisionsInBlock(shown).contains(wire), when + " nobody finds the wire at " + pos);
			for (WireBlockCollision piece : wire.collisionsInBlock(shown)) {
				Vector3d middle = piece.getAbsoluteInVector().add(piece.getAbsoluteOutVector(), new Vector3d()).mul(0.5);
				Vector3d[] of = wire.getWirePointsOf(piece.getWireName()).vertices();
				helper.assertTrue(piece.getBlockPos().equals(shown) && distance(of, middle) < 0.2, when + " a piece of the wire is at " + middle);
			}
		}
		helper.assertTrue(there > 0 && there < wire.blocksIn().size(), when + " the wire has " + there + " of " + wire.blocksIn().size() + " blocks on the next face");
		return wire;
	}

	private static double distance(Vector3d[] points, Vector3d pos) {
		double nearest = Double.MAX_VALUE;
		for (int i = 1; i < points.length; i++) {
			Vector3d way = points[i].sub(points[i - 1], new Vector3d());
			double t = Math.clamp(pos.sub(points[i - 1], new Vector3d()).dot(way) / way.lengthSquared(), 0.0, 1.0);
			nearest = Math.min(nearest, pos.distance(way.mul(t).add(points[i - 1])));
		}
		return nearest;
	}

	private static double length(Edge e, BlockPos up, BlockPos east) {
		return Math.sqrt(AcrossEdges.shown(e.level(), east, up).distSqr(up));
	}

	private static void cost(GameTestHelper helper, FakePlayer player, double expected) {
		int cost = 400 - IPawWireItemBase.getRemainingWire(player.getMainHandItem());
		helper.assertTrue(Math.abs(cost - expected) <= 2.0, "the wire took " + cost + " of the coil, not " + expected);
	}

	private static void wire(GameTestHelper helper) {
		AddonTests.onEdge(helper, -30, e -> {
			BlockPos up = e.at(-4, OVER);
			BlockPos east = e.real(e.at(OVER, -4));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				insulators(e, up, east);
				FakePlayer player = AddonTests.player(e, powerWire());
				link(e, player, up, east);
				NewWireCollision wire = hangs(helper, e, graph(e), up, east, "main", "at first");
				cost(helper, player, length(e, up, east));
				CompoundTag saved = graph(e).save(new CompoundTag(), e.level().registryAccess());
				WireGraph loaded = new WireGraph(WiresApi.PAW_CATENARY_WIRES, e.level()).load(e.level(), saved);
				helper.assertTrue(hangs(helper, e, loaded, up, east, "main", "after loading").blocksIn().equals(wire.blocksIn()), "the wire is elsewhere after loading");
				BlockPos blocked = wire.blocksIn().stream().filter(pos -> AcrossEdges.motion(e.level(), pos, up) != null && e.level().isEmptyBlock(pos)).findFirst().orElseThrow();
				e.set(blocked, CreateTestCases.IRON);
				helper.assertTrue(wires(graph(e), up).isEmpty(), "a block in the wire at " + blocked + " does not break it");
				e.set(blocked, Blocks.AIR.defaultBlockState());
				link(e, player, east, up);
				helper.assertTrue(wires(graph(e), up).size() == 1, "there is no second wire");
				e.level().destroyBlock(east, false);
				helper.assertTrue(wires(graph(e), up).isEmpty(), "the wire stays without its end");
				helper.succeed();
			});
		});
	}

	private static void catenary(GameTestHelper helper) {
		AddonTests.onEdge(helper, -336, e -> {
			BlockPos up = e.at(-4, OVER);
			BlockPos east = e.real(e.at(OVER, -4));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				cantilevers(e, up, east);
				FakePlayer player = AddonTests.player(e, catenaryWire());
				link(e, player, up, east);
				NewWireCollision wire = hangs(helper, e, graph(e), up, east, "contact", "at first");
				hangs(helper, e, graph(e), up, east, "tension", "at first");
				cost(helper, player, 2.0 * length(e, up, east));
				Vector3d[] upper = wire.getWirePointsOf("tension").vertices();
				double lowest = Double.MAX_VALUE;
				for (Vector3d point : upper) {
					double t = (point.x - upper[0].x) / (upper[upper.length - 1].x - upper[0].x);
					lowest = Math.min(lowest, point.y - (upper[0].y + t * (upper[upper.length - 1].y - upper[0].y)));
				}
				helper.assertTrue(lowest < -0.1, "the upper wire does not sag, its lowest point is " + lowest + " over a straight line");
				helper.succeed();
			});
		});
	}

	/** What a player does with a wire from the next face: an insulator on it, and then the shears. */
	private static void insulator(GameTestHelper helper) {
		AddonTests.onEdge(helper, -348, e -> {
			BlockPos up = e.at(-4, OVER);
			BlockPos east = e.real(e.at(OVER, -4));
			ServerLevel level = e.level();
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				insulators(e, up, east);
				FakePlayer player = AddonTests.player(e, powerWire());
				link(e, player, up, east);
				NewWireCollision wire = hangs(helper, e, graph(e), up, east, "main", "at first");
				WireEdge edge = wires(graph(e), up).getFirst();
				double far = wire.length("main") * 0.75;
				Vector3d place = wire.wirePosToWorldPos("main", far);
				helper.assertTrue(AcrossEdges.motion(level, vec(place), Vec3.atCenterOf(east)) == null, "the far part of the wire is at " + place);
				WireHitResult hit = new WireHitResult(vec(place), far, BlockPos.containing(vec(place)), graph(e).getId(), new WireId(edge.getId(), "main", edge.getType()));
				player.setItemInHand(InteractionHand.MAIN_HAND, ModBlocks.INSULATOR_BROWN.asStack());
				edge.getType().use(level, player, InteractionHand.MAIN_HAND, hit);
				var insulators = new ArrayList<>(edge.getDecorations());
				helper.assertTrue(insulators.size() == 1 && Math.abs(insulators.getFirst().getPos() - far) < 0.01, "the insulator is not where the player clicked");
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHEARS));
				edge.getType().use(level, player, InteractionHand.MAIN_HAND, hit);
				helper.assertTrue(wires(graph(e), up).isEmpty(), "the shears do not cut the wire");
				List<ItemEntity> dropped = level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(vec(place), 2.0, 2.0, 2.0), item -> ModBlocks.INSULATOR_BROWN.isIn(item.getItem()));
				helper.assertTrue(dropped.size() == 1, "the insulator does not fall from where it was");
				helper.succeed();
			});
		});
	}

	/** A player on the up face points at a tube of a cantilever of the east face, beside its block, and the wire starts there. */
	private static void reach(GameTestHelper helper) {
		AddonTests.onEdge(helper, -20, e -> {
			BlockPos up = e.at(-1, 3);
			BlockPos east = e.real(e.at(3, -1));
			cantilever(e, east, e.east(Direction.SOUTH));
			var tubes = ((CantileverBlockEntity) e.level().getBlockEntity(east)).getCantileverInteractionShape(0);
			Vector3d tube = new Vector3d(tubes.stayTubeRoot()).lerp(new Vector3d(tubes.front()), 0.8);
			Vec3 shown = AcrossEdges.shown(e.level(), vec(tube), Vec3.atCenterOf(up));
			FakePlayer player = AddonTests.player(e, catenaryWire());
			Vec3 eye = shown.add(-2.5, 2.5, 0.0);
			player.setPos(eye.x, eye.y - player.getEyeHeight(), eye.z);
			player.lookAt(EntityAnchorArgument.Anchor.EYES, shown);
			helper.assertTrue(e.real(BlockPos.containing(eye)).equals(BlockPos.containing(eye)), "the player is not over the up face");
			ItemStack coil = player.getMainHandItem();
			coil.getItem().use(e.level(), player, InteractionHand.MAIN_HAND);
			WireConnectionDataComponent started = (WireConnectionDataComponent) coil.get(component("wire_connection_data"));
			helper.assertTrue(started != null && started.customPointData().size() == 1, "the player does not find the cantilever of the next face");
			Vector3d start = WiresApi.NODE_DATA_REGISTRY.load(started.customPointData().getFirst()).toWorldPos(graph(e));
			helper.assertTrue(BlockPos.containing(vec(start)).equals(east), "the wire starts at " + start + ", not at " + east);
			helper.succeed();
		});
	}

	private static void limit(GameTestHelper helper) {
		AddonTests.onEdge(helper, -10, e -> {
			BlockPos up = e.at(-25, 14);
			BlockPos east = e.real(e.at(14, -25));
			SeamTests.whenTicking(helper, List.of(up, east), () -> {
				insulators(e, up, east);
				link(e, AddonTests.player(e, powerWire()), up, east);
				helper.assertTrue(wires(graph(e), up).isEmpty(), "a wire of " + length(e, up, east) + " blocks holds");
				helper.succeed();
			});
		});
	}
}

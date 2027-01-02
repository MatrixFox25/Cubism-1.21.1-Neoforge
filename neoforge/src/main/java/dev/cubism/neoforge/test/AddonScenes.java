package dev.cubism.neoforge.test;

import com.george_vi.electroenergetics.CEEItems;
import com.mrh0.createaddition.index.CAItems;
import com.pedrorok.hypertube.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionPacket;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.platform.Platform;
import dev.simulated_team.simulated.index.SimItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import org.antarcticgardens.cna.CNAItems;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** What the client run shows of each add-on of Create that is loaded, at the edge between the up and the east face. */
public final class AddonScenes {
	/** Lower wires would hang through the corner of the cube. */
	private static final int HEIGHT = 5;
	/** A player hangs under this chain. */
	private static final int RIDER = 7;

	private AddonScenes() {}

	/**
	 * {@code blocks} comes some ticks before {@code links}. Then the player clicks with {@code item} on what {@code ends} put
	 * on a post of each face, when there is any.
	 */
	public record Scene(String mod, Consumer<Edge> blocks, Consumer<Edge> links, Ends ends, Supplier<ItemStack> item) {
		public boolean loop() {
			return this.mod.equals("bits_n_bobs");
		}

		public void lay(ServerLevel level, int z, boolean linked) {
			Edge e = edge(level, z);
			if (linked) {
				this.links.accept(e);
				return;
			}
			this.blocks.accept(e);
			if (this.ends != null) {
				Edge own = edge(level, z + 2);
				for (int i = 1; i < 3; i++) {
					own.set(own.at(-1, i), CreateTestCases.IRON);
					own.set(own.real(own.at(i, -1)), CreateTestCases.IRON);
				}
				this.ends.put(own, own.at(-1, 3), own.real(own.at(3, -1)));
			}
		}
	}

	public interface Ends {
		void put(Edge e, BlockPos up, BlockPos east);
	}

	/** The edge at the top of the floor of the client run. */
	private static Edge edge(ServerLevel level, int z) {
		SeamLayout layout = SeamLayout.of(level);
		return new Edge(level, layout, layout.offsetX(SeamLayout.indexOf(Direction.UP)) + (199 - layout.centerY), 199, z);
	}

	public static List<Scene> loaded() {
		List<Scene> scenes = new ArrayList<>();
		with(scenes, "createaddition", () -> new Scene("createaddition", e -> CraftsAndAdditionsTestCases.wire(e, AddonTests.player(e, CAItems.COPPER_SPOOL.asStack()), HEIGHT), e -> {},
			CraftsAndAdditionsTestCases::ends, () -> CAItems.COPPER_SPOOL.asStack(4)));
		with(scenes, "create_new_age", () -> new Scene("create_new_age", e -> NewAgeTestCases.wire(e, AddonTests.player(e, ItemStack.EMPTY), HEIGHT),
			e -> NewAgeTestCases.wire(e, AddonTests.player(e, CNAItems.COPPER_WIRE.asStack()), HEIGHT), NewAgeTestCases::ends, () -> CNAItems.COPPER_WIRE.asStack(4)));
		with(scenes, "tfmg", () -> new Scene("tfmg", e -> FactoryTestCases.cable(e, AddonTests.player(e, FactoryTestCases.spool()), HEIGHT), e -> {}, FactoryTestCases::ends, FactoryTestCases::spool));
		with(scenes, "electroenergetics", () -> new Scene("electroenergetics", e -> ElectroEnergeticsTestCases.wire(e, AddonTests.player(e, CEEItems.COPPER_WIRE_SPOOL.asStack()), 3, HEIGHT), e -> {},
			ElectroEnergeticsTestCases::ends, () -> CEEItems.COPPER_WIRE_SPOOL.asStack(4)));
		with(scenes, "create_optical", () -> new Scene("create_optical", e -> OpticalTestCases.beam(e, 128), e -> {}, null, () -> ItemStack.EMPTY));
		with(scenes, "drivebywire", () -> new Scene("drivebywire", e -> DriveByWireTestCases.link(e, e.at(-3, 1), e.real(e.at(1, -3))), e -> {},
			DriveByWireTestCases::ends, () -> DriveByWireTestCases.wire()));
		with(scenes, "verticalchainconveyors", () -> new Scene("verticalchainconveyors", e -> chain(e, Direction.SOUTH, Items.CHAIN), e -> {}, (e, up, east) -> UprightChainTestCases.wheels(e, up, east, Direction.SOUTH, Direction.SOUTH, 32),
			() -> new ItemStack(Items.CHAIN, 16)));
		with(scenes, "createmoreconveyor", () -> new Scene("createmoreconveyor", e -> chain(e, Direction.DOWN, Items.GOLD_NUGGET), e -> {}, AddonScenes::flatWheels, () -> new ItemStack(Items.IRON_NUGGET, 16)));
		with(scenes, "create_hypertube", () -> new Scene("create_hypertube", e -> HypertubeTestCases.tunnel(HypertubeTestCases.behind(e), HEIGHT), e -> {}, HypertubeTestCases::ends, () -> ModBlocks.HYPERTUBE.asStack(16)));
		with(scenes, "bits_n_bobs", () -> new Scene("bits_n_bobs", e -> CogwheelChainTestCases.wheels(e, e.at(-3, RIDER), e.real(e.at(RIDER, -3)), 64), AddonScenes::cogwheels,
			(e, up, east) -> CogwheelChainTestCases.wheels(e, up, east, 32), () -> new ItemStack(Items.CHAIN, 16)));
		with(scenes, "ropeways", () -> new Scene("ropeways", RopewayTestCases::blocks, RopewayTestCases::links, RopewayTestCases::ends, RopewayTestCases::cable));
		with(scenes, "simulatedcoasters", () -> new Scene("simulatedcoasters", CoasterTestCases::blocks, CoasterTestCases::links, CoasterTestCases::ends, CoasterTestCases::trackItem));
		with(scenes, "simulated", () -> new Scene("simulated", RopeTestCases::ropes, e -> {}, RopeTestCases::ends, () -> SimItems.ROPE_COUPLING.asStack(4)));
		with(scenes, "aerocables", () -> new Scene("aerocables", AeroCableTestCases::cables, e -> {}, null, () -> ItemStack.EMPTY));
		with(scenes, "pantographsandwires", () -> new Scene("pantographsandwires", PantographTestCases::wires, e -> {}, PantographTestCases::insulators, PantographTestCases::powerWire));
		return scenes;
	}

	/** A ride of the player over the edge, from the blocks of the scene of that mod. */
	public record Ride(String mod, BiConsumer<Edge, ServerPlayer> start) {
		public void start(ServerLevel level, int z) {
			this.start.accept(edge(level, z), level.players().getFirst());
		}
	}

	public static List<Ride> rides() {
		List<Ride> rides = new ArrayList<>();
		with(rides, "create_hypertube", () -> new Ride("create_hypertube", (e, player) -> HypertubeTestCases.ride(HypertubeTestCases.behind(e), player, HEIGHT)));
		with(rides, "bits_n_bobs", () -> new Ride("bits_n_bobs", (e, player) -> CogwheelChainTestCases.ride(e, player, e.at(-3, RIDER))));
		with(rides, "ropeways", () -> new Ride("ropeways", RopewayTestCases::ride));
		with(rides, "simulatedcoasters", () -> new Ride("simulatedcoasters", CoasterTestCases::ride));
		with(rides, "simulated", () -> new Ride("simulated", RopeTestCases::ride));
		return rides;
	}

	private static void cogwheels(Edge e) {
		CogwheelChainTestCases.place(e, CreateTestCases.player(e.level(), GameType.CREATIVE), e.at(-3, RIDER), e.real(e.at(RIDER, -3)));
	}

	private static void chain(Edge e, Direction facing, Item item) {
		BlockPos up = e.at(-3, HEIGHT);
		BlockPos east = e.real(e.at(HEIGHT, -3));
		if (facing == Direction.DOWN) {
			flatWheels(e, up, east);
		} else {
			UprightChainTestCases.wheels(e, up, east, facing, facing, 32);
		}
		new ChainConveyorConnectionPacket(up, east, new ItemStack(item), true).handle(CreateTestCases.player(e.level(), GameType.CREATIVE));
	}

	private static void flatWheels(Edge e, BlockPos up, BlockPos east) {
		e.set(up, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		e.set(east, AllBlocks.CHAIN_CONVEYOR.getDefaultState());
		CreateTestCases.motor(e, up.below(), Direction.UP, 32);
	}

	private static <T> void with(List<T> scenes, String mod, Supplier<T> scene) {
		if (Platform.INSTANCE.isModLoaded(mod)) {
			scenes.add(scene.get());
		}
	}
}

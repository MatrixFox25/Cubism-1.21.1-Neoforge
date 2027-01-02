package dev.cubism.neoforge.test;

import dev.cubism.neoforge.test.SeamTests.Edge;
import dev.cubism.platform.Platform;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;

/** The tests of the add-ons of Create, each only with its mod. Their classes must not load without it. */
@GameTestHolder("cubism")
public final class AddonTests {
	/** Above the edge that the other tests use. */
	static final int Y = 230;

	private AddonTests() {}

	@GameTestGenerator
	public static Collection<TestFunction> addons() {
		List<TestFunction> tests = new ArrayList<>();
		with(tests, "createaddition", () -> CraftsAndAdditionsTestCases.all());
		with(tests, "create_new_age", () -> NewAgeTestCases.all());
		with(tests, "tfmg", () -> FactoryTestCases.all());
		with(tests, "electroenergetics", () -> ElectroEnergeticsTestCases.all());
		with(tests, "create_optical", () -> OpticalTestCases.all());
		with(tests, "drivebywire", () -> DriveByWireTestCases.all());
		with(tests, "verticalchainconveyors", () -> UprightChainTestCases.all());
		with(tests, "create_hypertube", () -> HypertubeTestCases.all());
		with(tests, "bits_n_bobs", () -> CogwheelChainTestCases.all());
		with(tests, "ropeways", () -> RopewayTestCases.all());
		with(tests, "simulatedcoasters", () -> CoasterTestCases.all());
		with(tests, "simulated", () -> RopeTestCases.all());
		with(tests, "aerocables", () -> AeroCableTestCases.all());
		with(tests, "pantographsandwires", () -> PantographTestCases.all());
		return tests;
	}

	private static void with(List<TestFunction> tests, String mod, Supplier<List<TestFunction>> all) {
		if (Platform.INSTANCE.isModLoaded(mod)) {
			tests.addAll(all.get());
		}
	}

	static void onEdge(GameTestHelper helper, int z, Consumer<Edge> test) {
		SeamTests.onEdge(helper, Y, z, test);
	}

	static FakePlayer player(Edge e, ItemStack stack) {
		FakePlayer player = CreateTestCases.player(e.level(), GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		return player;
	}

	static void click(Edge e, FakePlayer player, BlockPos pos, Direction side) {
		click(e, player, pos, side, Vec3.atCenterOf(pos));
	}

	static void click(Edge e, FakePlayer player, BlockPos pos, Direction side, Vec3 target) {
		player.setPos(target);
		player.gameMode.useItemOn(player, e.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(target, side, pos, false));
	}

	/** Saves a block entity and puts a new one with that in its place, as when its chunk loads again. */
	static void reload(Edge e, BlockPos pos) {
		BlockEntity old = e.level().getBlockEntity(pos);
		CompoundTag tag = old.saveWithFullMetadata(e.level().registryAccess());
		old.onChunkUnloaded();
		e.level().getChunkAt(pos).removeBlockEntity(pos);
		e.level().setBlockEntity(BlockEntity.loadStatic(pos, e.level().getBlockState(pos), tag, e.level().registryAccess()));
	}
}

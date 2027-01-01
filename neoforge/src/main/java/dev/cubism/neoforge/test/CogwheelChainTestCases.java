package dev.cubism.neoforge.test;

import com.kipti.bnb.content.kinetics.cogwheel_carriage.block.CogwheelChainCarriageBlockEntity;
import com.kipti.bnb.content.kinetics.cogwheel_carriage.contraption.CogwheelChainCarriageContraptionEntity;
import com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachment;
import com.kipti.bnb.content.kinetics.cogwheel_chain.behaviour.CogwheelChainBehaviour;
import com.kipti.bnb.content.kinetics.cogwheel_chain.edit.CogwheelChainPartialEditInsertionPlanner;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.ChainInteractionFailedException;
import com.kipti.bnb.content.kinetics.cogwheel_chain.riding.CogwheelChainRidingHelper;
import com.kipti.bnb.content.kinetics.cogwheel_chain.segment.CogwheelChainSegment;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.BnbCogwheelChainTypes;
import com.kipti.bnb.network.packets.from_client.PartialEditCogwheelChainPacket;
import com.kipti.bnb.network.packets.from_client.PlaceCogwheelChainPacket;
import com.kipti.bnb.registry.content.blocks.BnbKineticBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.test.SeamTests.Edge;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;

/** The chains of Bits 'n' Bobs between cogwheels. */
final class CogwheelChainTestCases {
	private CogwheelChainTestCases() {}

	static List<TestFunction> all() {
		return List.of(
			CreateTestCases.test("cogwheelChainGoesOverTheEdge", helper -> chain(helper, -220)),
			CreateTestCases.test("cogwheelChainLosesItsFirstCogwheel", helper -> first(helper, -230)),
			CreateTestCases.test("cogwheelGoesIntoAChainOverTheEdge", helper -> insert(helper, -240)),
			CreateTestCases.test("carriageHangsOnAChainFromOverTheEdge", helper -> carriage(helper, -250))
		);
	}

	/** A cogwheel about the edge. */
	static BlockState cog(Edge e, BlockPos pos, boolean large) {
		Direction axis = pos.equals(e.real(pos)) && e.layout().faceIndexAt(pos.getX()) == e.layout().faceIndexAt(e.last()) ? Direction.SOUTH : e.east(Direction.SOUTH);
		return (large ? BnbKineticBlocks.LARGE_FLANGED_COGWHEEL : BnbKineticBlocks.SMALL_FLANGED_COGWHEEL).getDefaultState().setValue(RotatedPillarBlock.AXIS, axis.getAxis());
	}

	static void wheels(Edge e, BlockPos up, BlockPos east, int speed) {
		e.set(up, cog(e, up, false));
		e.set(east, cog(e, east, false));
		CreateTestCases.motor(e, up.south(), Direction.NORTH, speed);
	}

	/** The player hangs on the chain that starts at {@code first}, where that goes toward the edge. */
	static void ride(Edge e, ServerPlayer player, BlockPos first) {
		player.setItemInHand(InteractionHand.MAIN_HAND, AllItems.WRENCH.asStack());
		for (float way = 0.0F; way < 40.0F; way += 0.5F) {
			CogwheelChainAttachment hanger = new CogwheelChainAttachment(first, way);
			Vec3 pos = hanger.getCurrentPosition(e.level());
			if (pos.x < first.getX() + 1.0 && hanger.getCurrentDirection(e.level()).x * Math.signum(hanger.getDistPerTick(e.level())) > 0.5) {
				player.teleportTo(pos.x, pos.y - 2.3, pos.z);
				Minecraft.getInstance().execute(() -> CogwheelChainRidingHelper.embark(hanger));
				return;
			}
		}
	}

	/** Chains the cogwheels as the clicks of a player do. */
	static void place(Edge e, ServerPlayer player, BlockPos... cogs) {
		BlockPos first = cogs[0];
		CogwheelChainCandidate start = CogwheelChainCandidate.getForBlock(e.level().getBlockState(first));
		PlacingCogwheelChain chain = new PlacingCogwheelChain(first, start.axis(), start.isLarge(), start.hasSmallCogwheelOffset());
		try {
			for (int i = 1; i <= cogs.length; i++) {
				BlockPos next = cogs[i % cogs.length];
				chain.tryAddNode(AcrossEdges.shown(e.level(), next, first), EdgeCogs.state(e.level(), next, first), BnbCogwheelChainTypes.CHAIN.get());
			}
			chain.tryCompleteLoop();
		} catch (ChainInteractionFailedException refused) {
			throw new IllegalStateException(refused);
		}
		new PlaceCogwheelChainPacket(chain, BnbCogwheelChainTypes.CHAIN.get(), 0, BuiltInRegistries.ITEM.wrapAsHolder(Items.CHAIN)).handle(player);
	}

	private static CogwheelChainBehaviour behaviour(Edge e, BlockPos pos) {
		return BlockEntityBehaviour.get(e.level(), pos, CogwheelChainBehaviour.TYPE);
	}

	private static boolean chained(Edge e, BlockPos pos) {
		return behaviour(e, pos).isPartOfChain();
	}

	/** All cogwheels turn one way about the edge. */
	private static void turns(GameTestHelper helper, Edge e, BlockPos pos, float speed) {
		float expected = e.layout().faceIndexAt(pos.getX()) == e.layout().faceIndexAt(e.last()) ? speed : speed * e.east(Direction.SOUTH).getAxisDirection().getStep();
		helper.assertTrue(CreateTestCases.speed(e, pos) == expected, "the cogwheel at " + pos + " turns at " + CreateTestCases.speed(e, pos) + ", not " + expected);
	}

	private static void chain(GameTestHelper helper, int z) {
		AddonTests.onEdge(helper, z, e -> {
			BlockPos up = e.at(-3, 4);
			BlockPos east = e.real(e.at(4, -4));
			e.set(up, cog(e, up, false));
			e.set(east, cog(e, east, true));
			CreateTestCases.motor(e, up.south(), Direction.NORTH, 32);
			FakePlayer player = AddonTests.player(e, new ItemStack(Items.CHAIN, 64));
			player.setPos(Vec3.atCenterOf(up));
			helper.runAfterDelay(10, () -> {
				place(e, player, up, east);
				int used = 64 - player.getMainHandItem().getCount();
				helper.assertTrue(used > 0 && used < 8, "the chain cost " + used);
				helper.assertTrue(chained(e, up) && chained(e, east), "the cogwheels are not chained");
				helper.runAfterDelay(30, () -> {
					float speed = CreateTestCases.speed(e, up);
					helper.assertTrue(Math.abs(speed) == 32.0F, "the first cogwheel turns at " + speed);
					turns(helper, e, east, speed / 2.0F);
					AddonTests.reload(e, up);
					AddonTests.reload(e, east);
					helper.runAfterDelay(45, () -> {
						helper.assertTrue(chained(e, up) && chained(e, east), "the chain is gone after loading");
						turns(helper, e, east, speed / 2.0F);
						player.gameMode.destroyBlock(east);
						helper.runAfterDelay(25, () -> {
							helper.assertTrue(!chained(e, up), "the chain is still there without its second cogwheel");
							helper.succeed();
						});
					});
				});
			});
		});
	}

	/** The rest of the chain starts on the next face then. */
	private static void first(GameTestHelper helper, int z) {
		AddonTests.onEdge(helper, z, e -> {
			BlockPos up = e.at(-5, 2);
			BlockPos east = e.real(e.at(4, -4));
			BlockPos other = e.at(-1, 5);
			e.set(up, cog(e, up, false));
			e.set(east, cog(e, east, true));
			e.set(other, cog(e, other, false));
			CreateTestCases.motor(e, other.south(), Direction.NORTH, 32);
			FakePlayer player = AddonTests.player(e, new ItemStack(Items.CHAIN, 64));
			player.setPos(Vec3.atCenterOf(up));
			helper.runAfterDelay(10, () -> {
				place(e, player, up, other, east);
				helper.runAfterDelay(30, () -> {
					float speed = CreateTestCases.speed(e, other);
					turns(helper, e, up, speed);
					turns(helper, e, east, speed / 2.0F);
					player.gameMode.destroyBlock(up);
					helper.runAfterDelay(45, () -> {
						helper.assertTrue(chained(e, other) && chained(e, east), "the rest of the chain is gone");
						helper.assertTrue(behaviour(e, other).isController() != behaviour(e, east).isController(), "the chain does not have one start");
						turns(helper, e, east, speed / 2.0F);
						helper.succeed();
					});
				});
			});
		});
	}

	private static void insert(GameTestHelper helper, int z) {
		AddonTests.onEdge(helper, z, e -> {
			BlockPos up = e.at(-4, 3);
			BlockPos east = e.real(e.at(3, -4));
			BlockPos between = e.real(e.at(5, 2));
			e.set(up, cog(e, up, false));
			e.set(east, cog(e, east, false));
			CreateTestCases.motor(e, up.south(), Direction.NORTH, 32);
			FakePlayer player = AddonTests.player(e, new ItemStack(Items.CHAIN, 64));
			player.setPos(Vec3.atCenterOf(up));
			helper.runAfterDelay(10, () -> {
				place(e, player, up, east);
				CogwheelChain chain = behaviour(e, up).getControlledChain();
				CogwheelChainSegment piece = CogwheelChainPartialEditInsertionPlanner.resolveBetweenNodesSegment(chain, 0);
				var nodes = CogwheelChainPartialEditInsertionPlanner.toWorldChain(chain, up).getNodes();
				player.setItemInHand(InteractionHand.MAIN_HAND, BnbKineticBlocks.SMALL_FLANGED_COGWHEEL.asStack());
				player.getInventory().add(new ItemStack(Items.CHAIN, 64));
				player.setPos(Vec3.atCenterOf(between));
				new PartialEditCogwheelChainPacket(up, between, e.east(Direction.SOUTH), 0, (piece.startDist() + piece.endDist()) / 2.0F, 0, 1, nodes.get(0), nodes.get(1),
					BnbCogwheelChainTypes.CHAIN.get(), BuiltInRegistries.ITEM.wrapAsHolder(Items.CHAIN)).handle(player);
				helper.assertTrue(e.level().getBlockEntity(between) != null, "the cogwheel is not placed: " + e.level().getBlockState(between));
				helper.runAfterDelay(30, () -> {
					helper.assertTrue(chained(e, up) && chained(e, east) && chained(e, between), "the cogwheel is not in the chain");
					turns(helper, e, between, CreateTestCases.speed(e, up));
					turns(helper, e, east, CreateTestCases.speed(e, up));
					helper.succeed();
				});
			});
		});
	}

	/** The chain is level over the east face, which is straight up and down as its first cogwheel has it. */
	private static void carriage(GameTestHelper helper, int z) {
		AddonTests.onEdge(helper, z, e -> {
			BlockPos up = e.at(-3, 5);
			BlockPos near = e.real(e.at(4, 1));
			BlockPos far = e.real(e.at(4, -9));
			BlockPos hanger = e.real(e.at(3, -4));
			SeamTests.whenTicking(helper, List.of(up, near, far), () -> {
				for (BlockPos pos : new BlockPos[] {up, near, far}) {
					e.set(pos, cog(e, pos, false));
				}
				CreateTestCases.motor(e, up.south(), Direction.NORTH, 16);
				FakePlayer player = AddonTests.player(e, new ItemStack(Items.CHAIN, 64));
				player.setPos(Vec3.atCenterOf(up));
				e.set(hanger, BnbKineticBlocks.COGWHEEL_CHAIN_CARRIAGE.getDefaultState());
				e.set(hanger.below(), CreateTestCases.IRON);
				helper.runAfterDelay(10, () -> {
					place(e, player, up, near, far);
					((CogwheelChainCarriageBlockEntity) e.level().getBlockEntity(hanger)).assembleNextTick = true;
					helper.runAfterDelay(20, () -> {
						CogwheelChainCarriageContraptionEntity carriage = only(helper, e, hanger);
						Vec3 start = carriage.position();
						helper.assertTrue(Math.abs(start.y - hanger.getY()) < 1.1, "the carriage is at " + start + ", not near " + hanger);
						helper.runAfterDelay(20, () -> {
							Vec3 end = carriage.position();
							helper.assertTrue(Math.abs(end.y - start.y) < 0.01 && start.distanceTo(end) > 0.3 && Math.abs(end.z - start.z) + Math.abs(end.x - start.x) - start.distanceTo(end) < 0.01,
								"the carriage went from " + start + " to " + end);
							helper.succeed();
						});
					});
				});
			});
		});
	}

	private static CogwheelChainCarriageContraptionEntity only(GameTestHelper helper, Edge e, BlockPos pos) {
		List<CogwheelChainCarriageContraptionEntity> carriages = e.level().getEntitiesOfClass(CogwheelChainCarriageContraptionEntity.class, new AABB(pos).inflate(6.0));
		helper.assertTrue(carriages.size() == 1, "there are " + carriages.size() + " carriages: "
			+ ((e.level().getBlockEntity(pos) instanceof CogwheelChainCarriageBlockEntity block && block.getLastException() != null) ? block.getLastException().component.getString() : ""));
		return carriages.getFirst();
	}
}

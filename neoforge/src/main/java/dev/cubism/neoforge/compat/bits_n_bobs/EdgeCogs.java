package dev.cubism.neoforge.compat.bits_n_bobs;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainPathfinder;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PathedCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelNode;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.ResidualChainResult;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.ChainInteractionFailedException;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The chains of Bits 'n' Bobs between cogwheels. A chain has the places and the axes of all cogwheels as the face of the
 * first one has them, and a cogwheel has the way to the first one as its own face has it.
 */
public final class EdgeCogs {
	private EdgeCogs() {}

	/** The state of the block at {@code pos}, which can lie over an edge, as the face of {@code near} has it. */
	public static BlockState state(Level level, BlockPos pos, BlockPos near) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		return turned(level, level.getBlockState(stored), stored, near);
	}

	/** The state of a block at {@code pos}, as the face of {@code near} has it. */
	public static BlockState turned(Level level, BlockState state, BlockPos pos, BlockPos near) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null || AcrossEdges.motion(level, pos, near) == null ? state
			: SeamStates.turn(layout, state, layout.faceIndexAt(pos.getX()), layout.faceIndexAt(near.getX()));
	}

	/** A chain that the mod made from another one can start at a cogwheel on the next face. Then it goes to that face, or is null on the right face. */
	public static @Nullable ResidualChainResult ownFace(Level level, CogwheelChain chain, PlacingCogwheelChain source) {
		BlockPos shown = source.getFirstNode().pos();
		BlockPos first = AcrossEdges.stored(level, shown);
		int[] m = AcrossEdges.motion(level, shown, first);
		if (m == null) {
			return null;
		}
		PlacingCogwheelChain placing = new PlacingCogwheelChain(source.getNodes().stream().map(node -> new PlacingCogwheelNode(
			AcrossEdges.shown(level, node.pos(), first), axis(m, node.rotationAxis()), node.isLarge(), node.hasSmallCogwheelOffset())).toList());
		try {
			List<PathedCogwheelNode> path = CogwheelChainPathfinder.buildChainPath(placing);
			return path == null ? null : new ResidualChainResult(new CogwheelChain(path, chain.getChainType(), chain.getReturnedItem()), placing);
		} catch (ChainInteractionFailedException e) {
			return null;
		}
	}

	private static Direction.Axis axis(int[] m, Direction.Axis axis) {
		return SeamInteraction.rotate(m, Direction.fromAxisAndDirection(axis, Direction.AxisDirection.POSITIVE)).getAxis();
	}
}

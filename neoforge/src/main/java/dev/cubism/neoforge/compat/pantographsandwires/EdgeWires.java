package dev.cubism.neoforge.compat.pantographsandwires;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import de.mrjulsen.wires.IWireType;
import de.mrjulsen.wires.WireBatch;
import de.mrjulsen.wires.WireCreationContext;
import de.mrjulsen.wires.graph.NewWireCollision;
import de.mrjulsen.wires.graph.NewWireCollision.WireBlockCollision;
import de.mrjulsen.wires.graph.WireEdge;
import de.mrjulsen.wires.graph.WireNode;
import de.mrjulsen.wires.graph.data.WireConnectionData;
import de.mrjulsen.wires.graph.data.provider.BasicConnectorDataProvider;
import de.mrjulsen.wires.graph.data.provider.CantileverConnectorDataProvider;
import de.mrjulsen.wires.graph.data.provider.ConnectorDataProvider;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.pantographsandwires.mixin.WireNodeInvoker;
import dev.cubism.seam.SeamInteraction;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/**
 * A wire hangs in the frame of the face of its first end, with the other end where it shows there. The blocks that it goes
 * through are kept where they are stored, each with the piece of the wire as the face of that block has it.
 */
public final class EdgeWires {
	private EdgeWires() {}

	public static Vec3 vec(Vector3d pos) {
		return new Vec3(pos.x, pos.y, pos.z);
	}

	public static Vector3d move(int[] m, Vector3d pos) {
		Vec3 moved = SeamInteraction.move(m, vec(pos));
		return new Vector3d(moved.x, moved.y, moved.z);
	}

	public static Vector3d rotate(int[] m, Vector3d way) {
		Vec3 turned = SeamInteraction.rotate(m, vec(way));
		return new Vector3d(turned.x, turned.y, turned.z);
	}

	/** Where a place shows on the face of {@code near}. */
	public static Vector3d shown(Level level, Vector3d pos, Vector3d near) {
		int[] m = AcrossEdges.motion(level, vec(pos), vec(near));
		return m == null ? pos : move(m, pos);
	}

	/**
	 * The distance between two ends, or from an end to where a player points. An end on a block has the place of the lowest
	 * corner of the block, and on the next face that is another corner.
	 */
	public static double distance(Level level, Vector3d from, Vector3d to) {
		BlockPos block = BlockPos.containing(to.x, to.y, to.z);
		if (to.equals(block.getX(), block.getY(), block.getZ())) {
			BlockPos shown = AcrossEdges.shown(level, block, BlockPos.containing(from.x, from.y, from.z));
			return from.distance(shown.getX(), shown.getY(), shown.getZ());
		}
		return from.distance(shown(level, to, from));
	}

	/** A place on the face that holds the block there. */
	public static Vector3d stored(Level level, Vector3d pos) {
		Vec3 stored = AcrossEdges.stored(level, vec(pos));
		return new Vector3d(stored.x, stored.y, stored.z);
	}

	/** Builds a wire with its second end in the frame of the first one. */
	public static WireBatch build(
		Level cube, IWireType type, WireCreationContext context, BlockAndTintGetter level, WireConnectionData data, WireEdge edge, WireNode first, WireNode second,
		Operation<WireBatch> original
	) {
		int[] m = AcrossEdges.motion(cube, vec(second.getPos()), vec(first.getPos()));
		if (m == null) {
			return original.call(type, context, level, data, edge, first, second);
		}
		WireNode shown = WireNodeInvoker.cubism$create(second.getGraph(), second.getData(), second.getId());
		shown.setPos(move(m, second.getPos()));
		return original.call(type, context, level, new WireConnectionData(data.customData(), data.connectorA(), turned(m, data.connectorB())), edge, first, shown);
	}

	private static ConnectorDataProvider turned(int[] m, ConnectorDataProvider connector) {
		if (connector instanceof CantileverConnectorDataProvider cantilever) {
			return new TurnedCantilever(m, cantilever);
		}
		return connector instanceof BasicConnectorDataProvider basic ? new BasicConnectorDataProvider(rotate(m, basic.getAttachOffset())) : connector;
	}

	/** The cantilever of another face. The room between its two wires is not upward in this frame any more. */
	public static final class TurnedCantilever extends CantileverConnectorDataProvider {
		public final double room;

		private TurnedCantilever(int[] m, CantileverConnectorDataProvider cantilever) {
			super(rotate(m, cantilever.getAttachOffset()), rotate(m, cantilever.getTensionWireAttachOffset()));
			this.room = cantilever.getTensionWireAttachOffset().y - cantilever.getAttachOffset().y;
		}
	}

	/** The pieces of a wire by the blocks that they go through, each where that block is stored. */
	public static Map<BlockPos, WireBlockCollision> onEachFace(Level level, NewWireCollision wire, Map<BlockPos, WireBlockCollision> pieces) {
		Map<BlockPos, WireBlockCollision> stored = new HashMap<>();
		pieces.forEach((pos, piece) -> {
			BlockPos owner = AcrossEdges.stored(level, pos);
			stored.put(owner, turned(level, wire, piece, owner));
		});
		return stored;
	}

	/** The pieces of a wire in a block. Past the wedge of a face, this turns what the next face has there. */
	public static Collection<WireBlockCollision> inBlock(Level level, NewWireCollision wire, BlockPos pos, Function<BlockPos, Collection<WireBlockCollision>> pieces) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		Collection<WireBlockCollision> there = pieces.apply(stored);
		return stored.equals(pos) || there.isEmpty() ? there : List.copyOf(there.stream().map(piece -> turned(level, wire, piece, pos)).toList());
	}

	private static WireBlockCollision turned(Level level, NewWireCollision wire, WireBlockCollision piece, BlockPos to) {
		int[] m = AcrossEdges.motion(level, piece.getBlockPos(), to);
		return m == null ? piece : new WireBlockCollision(wire, piece.getWireName(), to,
			move(m, piece.getAbsoluteInVector()).sub(to.getX(), to.getY(), to.getZ()), move(m, piece.getAbsoluteOutVector()).sub(to.getX(), to.getY(), to.getZ()));
	}
}

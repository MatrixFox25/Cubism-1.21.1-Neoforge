package dev.cubism.compat.alternate_current.mixin;

import alternate.current.wire.Node;
import alternate.current.wire.WireHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Alternate Current works out the power of dust in a network of its own, in place of the code of vanilla that
 * {@code RedstoneWireMixin} changes. Dust that a node meets across a seam is the dust of the face that owns the
 * position, so a network goes on over an edge.
 */
@Mixin(value = WireHandler.class, remap = false)
public abstract class WireHandlerMixin {
	@Shadow
	@Final
	private ServerLevel level;

	@Shadow
	private Node getOrAddNode(BlockPos pos) {
		throw new AssertionError();
	}

	/**
	 * Two nodes that are neighbors hold each other by direction. The dust across a seam has other directions, and its
	 * own neighbor would be lost, so neither node holds the other here.
	 */
	@WrapMethod(method = "getNeighbor")
	private Node cubism$dustAcrossSeam(Node node, int direction, Operation<Node> original) {
		BlockPos owner = SeamContact.loadedOwner(this.level, ((NodeAccessor) node).cubism$pos().relative(WireHandler.Directions.ALL[direction]));
		return owner != null && this.level.getBlockState(owner).is(Blocks.REDSTONE_WIRE) ? this.getOrAddNode(owner) : original.call(node, direction);
	}
}

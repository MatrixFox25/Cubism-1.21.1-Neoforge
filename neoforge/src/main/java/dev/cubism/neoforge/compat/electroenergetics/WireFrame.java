package dev.cubism.neoforge.compat.electroenergetics;

import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.simulation.infrastructure.detached_nodes.DetachedNodeHelper;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A wire hangs in the frame of the face of its first node. The place of the second node goes into that frame. */
public final class WireFrame {
	private WireFrame() {}

	/** A place as the face of {@code first} has it. */
	public static @Nullable Vec3 shown(Level level, @Nullable Vec3 pos, @Nullable InWorldNode first) {
		Vec3 near = pos == null || first == null ? null : place(level, first);
		return near == null ? pos : AcrossEdges.shown(level, pos, near);
	}

	/** Where a node is. One that hangs free has no block, and its block position is far outside of the world. */
	public static @Nullable Vec3 place(Level level, InWorldNode node) {
		return DetachedNodeHelper.isDetached(node) ? node.getPosition(level) : Vec3.atCenterOf(node.sourcePos());
	}
}

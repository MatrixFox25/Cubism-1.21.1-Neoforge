package dev.cubism.neoforge.compat.ropeways;

import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** The path of a rope in the frame of one face. */
public interface CubePath {
	List<RopeNode> cubism$nodes();

	/** The rope of the path, when it goes over more than one face. */
	@Nullable CubeRope cubism$rope();

	void cubism$rope(CubeRope rope, int face);
}

package dev.cubism.neoforge.compat.ropeways;

import org.jetbrains.annotations.Nullable;

/** A wheel in the frame of another face than its own. */
public interface TurnedNode {
	/** The rotation from the face of the wheel to the frame that the node is in, or null in its own. */
	int @Nullable [] cubism$turn();

	void cubism$turn(int @Nullable [] turn);
}

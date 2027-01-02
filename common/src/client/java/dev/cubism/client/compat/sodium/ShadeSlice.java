package dev.cubism.client.compat.sodium;

import dev.cubism.cube.SeamLayout;
import org.jspecify.annotations.Nullable;

/** Implemented by the slice of Sodium. */
public interface ShadeSlice {
	/** Sets the block that the mesher is about to render, which the shade of its faces depends on. */
	void cubism$setShadePos(int x, int y, int z);

	/** The cube of the level that the slice is of, which need not be the level that the client draws right now. */
	@Nullable SeamLayout cubism$layout();
}

package dev.cubism.neoforge.compat.simulatedcoasters;

import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/** An anchor that shows on the faces beside its own. */
public interface TurnedAnchor {
	/** The anchor as it shows at a place past the edge. What is done to it is done to this anchor. */
	CoasterAnchorpointBlockEntity cubism$shownAt(BlockPos pos, BlockState state);

	/** Takes over the tracks and settings of another anchor. */
	void cubism$showAs(CoasterAnchorpointBlockEntity real, int[] motion);

	/** Gives the tracks that were put straight into this view to the anchor that it shows. */
	void cubism$giveBack(CoasterAnchorpointBlockEntity real, int[] motion);
}

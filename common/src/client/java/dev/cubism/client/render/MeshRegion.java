package dev.cubism.client.render;

import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * The blocks that a section is built from. It knows the cube of its own level: with a mod that shows other dimensions, the
 * workers build sections of more than one level, and {@link dev.cubism.client.SeamClient#layout} is that of one of them.
 */
public interface MeshRegion {
	@Nullable SeamLayout cubism$layout();

	/** The cube that holds the blocks of a getter. Getters of other mods have no level, and count as part of the level that is drawn. */
	static @Nullable SeamLayout layout(BlockAndTintGetter blocks) {
		return blocks instanceof MeshRegion region ? region.cubism$layout()
			: blocks instanceof Level level ? SeamLayout.of(level) : dev.cubism.client.SeamClient.layout;
	}
}

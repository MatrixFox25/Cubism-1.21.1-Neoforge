package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.fluids.PipeConnection;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(PipeConnection.class)
public abstract class PipeConnectionMixin {
	@Shadow
	public Direction side;

	/**
	 * A network that came over an edge names this pipe in the frame of its start, but the side of the connection is in the
	 * frame of the pipe. While the chunk across an edge is not loaded the pipe waits, as at the end of the loaded chunks:
	 * the cleared air there would read as an open end, and the pipe would pour out.
	 */
	@WrapMethod(method = "determineSource")
	private boolean cubism$sourceAcrossEdge(Level level, BlockPos pos, Operation<Boolean> original) {
		BlockPos real = AcrossEdges.real(level, pos);
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout != null && SeamInteraction.loadedOwner(level, layout, real.relative(this.side)) == null) {
			return false;
		}
		// The client keeps cleared air past the wedge. As in the prediction of a click, the reads go to the next face.
		return level.isClientSide() ? SeamInteraction.predict(() -> original.call(level, real)) : original.call(level, real);
	}
}

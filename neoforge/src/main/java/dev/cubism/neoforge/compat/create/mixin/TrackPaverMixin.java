package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackPaver;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(TrackPaver.class)
public abstract class TrackPaverMixin {
	/** Create paves under a curve column by column. Girders are a part of the curve, and here it only counts them. */
	@WrapMethod(method = "paveCurve")
	private static int cubism$noColumnsOverEdge(Level level, BezierConnection curve, Block block, boolean simulate, Set<BlockPos> visited, Operation<Integer> original) {
		return EdgeCurve.motion(curve) != null && !AllBlocks.METAL_GIRDER.is(block) ? 0 : original.call(level, curve, block, simulate, visited);
	}
}

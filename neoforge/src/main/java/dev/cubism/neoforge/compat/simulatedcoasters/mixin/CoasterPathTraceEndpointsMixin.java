package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathEdge;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraph;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathTraceEndpoints;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CoasterPathTraceEndpoints.class, remap = false)
public abstract class CoasterPathTraceEndpointsMixin {
	/** Away from the edge, the tracks of the next face stop being in this frame. They are not open there. */
	@ModifyReturnValue(method = "pathOpenEndRefs", at = @At("RETURN"))
	private static List<CoasterPathTraceEndpoints.OpenEndRef> cubism$goesOn(
		List<CoasterPathTraceEndpoints.OpenEndRef> ends, @Local(argsOnly = true) Level level, @Local(argsOnly = true) CoasterPathGraph graph
	) {
		return ends.stream().filter(end -> {
			CoasterPathEdge edge = graph.edges().get(end.edgeIndex());
			BlockPos pos = end.atFrom() ? edge.from() : edge.to();
			if (!EdgeCoasters.pastEdge(level, pos)) {
				return true;
			}
			CoasterAnchorpointBlockEntity anchor = EdgeCoasters.real(level, pos);
			return anchor != null && anchor.legCount() < 2;
		}).toList();
	}
}

package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraph;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = CoasterPathGraph.class, remap = false)
public abstract class CoasterPathGraphMixin {
	/** A chunk that loads has no anchors past the edge. Those are in chunks of the next face. */
	@ModifyExpressionValue(method = "removeGhostNodesMissingAnchors", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object cubism$onlyStored(Object nodes, @Local(argsOnly = true) ServerLevel level) {
		return nodes instanceof Set<?> set ? set.stream().filter(pos -> !EdgeCoasters.pastEdge(level, (BlockPos) pos)).collect(Collectors.toSet()) : nodes;
	}

	@WrapOperation(method = "removeGhostNodesMissingAnchors", at = {
		@At(value = "INVOKE", target = "Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathGraph;removeEdgesTouching(Ljava/util/Set;)V"),
		@At(value = "INVOKE", target = "Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathGraph;removeNodesIn(Ljava/util/Set;)V")
	})
	private void cubism$removeOnEachFace(CoasterPathGraph graph, Set<BlockPos> gone, Operation<Void> original, @Local(argsOnly = true) ServerLevel level) {
		original.call(graph, EdgeCoasters.everywhere(level, gone));
	}
}

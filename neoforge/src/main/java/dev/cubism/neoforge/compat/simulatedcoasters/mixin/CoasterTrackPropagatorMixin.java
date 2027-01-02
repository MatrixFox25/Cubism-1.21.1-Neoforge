package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathEdge;
import dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraph;
import dev.silvergold.simulatedcoasters.track.graph.CoasterTrackPropagator;
import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The parts of the graph that change are named by the anchors that are stored, and the tracks near an edge are in it once for each face. */
@Mixin(value = CoasterTrackPropagator.class, remap = false)
public abstract class CoasterTrackPropagatorMixin {
	@ModifyVariable(method = "collectAnchorSeeds", at = @At("HEAD"), argsOnly = true)
	private static Collection<BlockPos> cubism$storedSeeds(Collection<BlockPos> positions, @Local(argsOnly = true) ServerLevel level) {
		Set<BlockPos> known = new HashSet<>(positions);
		known.remove(null);
		return EdgeCoasters.stored(level, known);
	}

	@ModifyReturnValue(method = {"regionFromSeeds", "unionComponents"}, at = @At("RETURN"))
	private static Set<BlockPos> cubism$storedRegion(Set<BlockPos> region, @Local(argsOnly = true) ServerLevel level) {
		return EdgeCoasters.stored(level, region);
	}

	@WrapOperation(method = "updateRegionWithFixedRegion", at = {
		@At(value = "INVOKE", target = "Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathGraph;removeEdgesTouching(Ljava/util/Set;)V"),
		@At(value = "INVOKE", target = "Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathGraph;removeNodesIn(Ljava/util/Set;)V")
	})
	private static void cubism$removeOnEachFace(CoasterPathGraph graph, Set<BlockPos> region, Operation<Void> original, @Local(argsOnly = true) ServerLevel level) {
		original.call(graph, EdgeCoasters.everywhere(level, region));
	}

	@WrapOperation(method = "rebuildGraphInRegion", at = @At(value = "INVOKE", target = "Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathGraph;addEdge(Ldev/silvergold/simulatedcoasters/track/graph/CoasterPathEdge;)V"))
	private static void cubism$addOnEachFace(CoasterPathGraph graph, CoasterPathEdge edge, Operation<Void> original, @Local(argsOnly = true) ServerLevel level) {
		EdgeCoasters.add(level, graph, edge);
	}
}

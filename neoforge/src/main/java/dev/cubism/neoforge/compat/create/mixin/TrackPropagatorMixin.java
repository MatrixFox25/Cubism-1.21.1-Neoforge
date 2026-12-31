package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackPropagator;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Mixin(TrackPropagator.class)
public abstract class TrackPropagatorMixin {
	/** When a track at an edge goes, the end of the track that met it is looked at again too, or it kept its link. */
	@WrapOperation(method = "onRailRemoved", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/track/ITrackBlock;getConnected(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;ZLcom/simibubi/create/content/trains/graph/TrackNodeLocation;)Ljava/util/Collection;"))
	private static Collection<DiscoveredLocation> cubism$endsAcrossEdge(ITrackBlock track, BlockGetter getter, BlockPos pos, BlockState state, boolean linear, TrackNodeLocation from, Operation<Collection<DiscoveredLocation>> original) {
		Collection<DiscoveredLocation> ends = original.call(track, getter, pos, state, linear, from);
		List<DiscoveredLocation> all = new ArrayList<>(ends);
		if (getter instanceof Level level) {
			for (DiscoveredLocation end : ends) {
				DiscoveredLocation across = CubeTracks.twin(level, end);
				if (across != null) {
					all.add(across);
				}
			}
		}
		return all;
	}
}

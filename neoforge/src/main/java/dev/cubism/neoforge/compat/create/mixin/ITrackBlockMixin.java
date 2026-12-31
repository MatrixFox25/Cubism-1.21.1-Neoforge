package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation.DiscoveredLocation;
import com.simibubi.create.content.trains.track.ITrackBlock;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Collection;

@Mixin(ITrackBlock.class)
public interface ITrackBlockMixin {
	/** The search along a track goes on over an edge. A linear search, which builds trains and finds signals, stays on its face. */
	@ModifyReturnValue(method = "walkConnectedTracks", at = @At("RETURN"))
	private static Collection<DiscoveredLocation> cubism$trackAcrossEdge(Collection<DiscoveredLocation> ends, BlockGetter getter, TrackNodeLocation location, boolean linear) {
		DiscoveredLocation across = linear || !(getter instanceof Level level) ? null : CubeTracks.across(level, location);
		if (across != null) {
			ends.add(across);
		}
		return ends;
	}
}

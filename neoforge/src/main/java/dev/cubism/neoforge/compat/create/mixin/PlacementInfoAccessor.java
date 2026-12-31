package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.trains.track.TrackPlacement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(TrackPlacement.PlacementInfo.class)
public interface PlacementInfoAccessor {
	@Accessor("end1Extent")
	void cubism$end1Extent(int extent);

	@Accessor("end2Extent")
	void cubism$end2Extent(int extent);
}

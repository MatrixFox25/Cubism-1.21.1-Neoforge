package dev.cubism.neoforge.client.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.silvergold.simulatedcoasters.track.CoasterTrackPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = CoasterTrackPlacement.class, remap = false)
public abstract class CoasterTrackPreviewMixin {
	@ModifyVariable(method = {"shouldSkipAnchorPreviewDraw", "placementHasNeighborsToCoSmooth"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static BlockPos cubism$shownOnThisFace(BlockPos second, @Local(argsOnly = true) Level level, @Local(argsOnly = true, ordinal = 0) BlockPos first) {
		return AcrossEdges.shown(level, second, first);
	}
}

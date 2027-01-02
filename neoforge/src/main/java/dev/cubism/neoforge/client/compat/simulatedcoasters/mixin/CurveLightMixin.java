package dev.cubism.neoforge.client.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A track has the light of the face that it goes over. */
@Mixin(targets = {
	"dev.silvergold.simulatedcoasters.client.track.AnchorPeerTrackCurveBerRender", "dev.silvergold.simulatedcoasters.client.track.ChainLiftRibbonMeshCache",
	"dev.silvergold.simulatedcoasters.client.track.ChainLiftSpanEndcapRenderer", "dev.silvergold.simulatedcoasters.client.track.CoasterTrackAnchorGirderBeam",
	"dev.silvergold.simulatedcoasters.client.track.CoasterTrackAnchorJunctionPlate"
}, remap = false)
public abstract class CurveLightMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$lightOverEdge(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		return FaceLightmaps.tag(original.call(level, stored), stored);
	}
}

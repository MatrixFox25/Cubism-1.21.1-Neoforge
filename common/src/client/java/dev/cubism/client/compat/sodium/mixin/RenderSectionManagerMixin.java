package dev.cubism.client.compat.sodium.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.client.compat.sodium.SeamFaces;
import net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RenderSectionManager.class, remap = false)
public abstract class RenderSectionManagerMixin {
	/** The render lists follow right after this call. {@link SectionCollectorMixin} measures them with this distance. */
	@ModifyExpressionValue(method = "createTerrainRenderList", at = @At(value = "INVOKE",
		target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/RenderSectionManager;getSearchDistance()F"))
	private float cubism$reachGround(float distance) {
		return SeamFaces.searchDistance(distance);
	}
}

package dev.cubism.neoforge.clientmixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The queue of the compile threads takes the nearest section first. By the distance in storage, those of another face came
 * after every section of the camera face, and the next face stayed away while chunks loaded. Sable replaces the method,
 * see {@code CoreMixinPlugin}.
 */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class RenderSectionDistanceMixin {
	@Shadow @Final BlockPos.MutableBlockPos origin;

	@WrapOperation(method = "getDistToPlayerSqr", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getPosition()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$distanceInFace(Camera camera, Operation<Vec3> original) {
		Vec3 position = original.call(camera);
		SeamLayout layout = SeamClient.layout;
		return layout == null ? position : SeamInteraction.intoRegionOf(layout, position, this.origin.getX() + 8, this.origin.getZ() + 8);
	}
}

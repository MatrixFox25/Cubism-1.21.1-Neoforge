package dev.cubism.neoforge.clientmixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.client.TurnedFaces;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The water and the ice of a section sort by their distance to the camera, which another face sees from its own frame. */
@Mixin(SectionRenderDispatcher.RenderSection.class)
public abstract class TurnedSectionMixin {
	@WrapOperation(method = "createVertexSorting", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher;getCameraPosition()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$sortFromFace(SectionRenderDispatcher dispatcher, Operation<Vec3> original) {
		return TurnedFaces.sortCamera(original.call(dispatcher), ((SectionRenderDispatcher.RenderSection) (Object) this).getOrigin());
	}
}

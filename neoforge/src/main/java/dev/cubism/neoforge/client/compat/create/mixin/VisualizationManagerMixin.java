package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.neoforge.client.TurnedFaces;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Flywheel draws shafts, trains and other machines where they are stored, and the renderers of Create draw nothing then.
 * On the other faces nobody sees that place, so the renderers draw there.
 */
@Mixin(VisualizationManager.class)
public interface VisualizationManagerMixin {
	@ModifyReturnValue(method = "supportsVisualization", at = @At("RETURN"))
	private static boolean cubism$notOnOtherFaces(boolean supported) {
		return supported && !TurnedFaces.drawingBodies();
	}
}

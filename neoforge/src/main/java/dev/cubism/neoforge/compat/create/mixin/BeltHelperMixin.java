package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BeltHelper.class)
public abstract class BeltHelperMixin {
	@Inject(method = "getPositionForOffset", at = @At("HEAD"), cancellable = true)
	private static void cubism$cellOverEdge(BeltBlockEntity controller, int offset, CallbackInfoReturnable<BlockPos> cir) {
		EdgeBelt.Path path = EdgeBelt.path(controller);
		if (path != null) {
			cir.setReturnValue(path.cell(offset));
		}
	}

	@Inject(method = "getVectorForOffset", at = @At("HEAD"), cancellable = true)
	private static void cubism$placeOverEdge(BeltBlockEntity controller, float offset, CallbackInfoReturnable<Vec3> cir) {
		EdgeBelt.Path path = EdgeBelt.path(controller);
		if (path != null) {
			cir.setReturnValue(EdgeBelt.place(path, offset));
		}
	}
}

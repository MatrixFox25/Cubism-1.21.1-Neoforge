package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.transport.BeltMovementHandler;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(BeltMovementHandler.class)
public abstract class BeltMovementHandlerMixin {
	/** The controller moves all that stands on a belt, but its speed is that of its own face. */
	@WrapMethod(method = "transportEntity")
	private static void cubism$speedOfSegment(BeltBlockEntity controller, Entity entity, BeltMovementHandler.TransportedEntityInfo info, Operation<Void> original) {
		BlockPos pos = EdgeBelt.path(controller) == null ? null : ((TransportedEntityInfoAccessor) info).cubism$lastCollidedPos();
		original.call(pos != null && controller.getLevel().getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : controller, entity, info);
	}
}

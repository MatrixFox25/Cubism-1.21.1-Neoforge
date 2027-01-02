package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.wire.interaction.WireInteractionBehaviour;
import com.george_vi.electroenergetics.content.wire_spool.EmptySpoolWireInteractionBehaviour;
import com.george_vi.electroenergetics.content.wire_spool.WireCuttersWireInteractionBehaviour;
import com.george_vi.electroenergetics.foundation.nodes.NodeConnectionPoint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The sound of work on a wire comes from the wire. */
@Mixin({WireInteractionBehaviour.class, WireCuttersWireInteractionBehaviour.class, EmptySpoolWireInteractionBehaviour.class})
public abstract class WireInteractionBehaviourMixin {
	@WrapOperation(method = {"interactWire", "attachToWire"}, at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/NodeConnectionPoint;posAt(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$placeOnWire(NodeConnectionPoint point, Vec3 first, Vec3 second, float sag, Operation<Vec3> original, @Local(argsOnly = true) Level level) {
		return original.call(point, first, AcrossEdges.shown(level, second, first), sag);
	}
}

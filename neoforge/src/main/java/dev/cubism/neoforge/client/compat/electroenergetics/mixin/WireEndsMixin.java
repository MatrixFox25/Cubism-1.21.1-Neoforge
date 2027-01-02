package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.client.WireEffects;
import com.george_vi.electroenergetics.content.wire.interaction.WireInteractionHandler;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.foundation.nodes.NodeConnectionPoint;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.cubism.neoforge.compat.electroenergetics.WireFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wire under the crosshair, and what drips from a wire. */
@Mixin({WireEffects.class, WireInteractionHandler.class})
public abstract class WireEndsMixin {
	@WrapOperation(method = "*", at = {
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNodeConnection;node1()Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;"),
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNodeConnection;node2()Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;")
	}, require = 0)
	private static InWorldNode cubism$wire(InWorldNodeConnection wire, Operation<InWorldNode> original, @Share("first") LocalRef<InWorldNode> first) {
		first.set(wire.node1());
		return original.call(wire);
	}

	@WrapOperation(method = "*", at = {
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/NodeConnectionPoint;node1()Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;"),
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/NodeConnectionPoint;node2()Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;")
	}, require = 0)
	private static InWorldNode cubism$pointOnWire(NodeConnectionPoint point, Operation<InWorldNode> original, @Share("first") LocalRef<InWorldNode> first) {
		first.set(point.node1());
		return original.call(point);
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;getPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$endAcrossEdge(InWorldNode node, Level level, Operation<Vec3> original, @Share("first") LocalRef<InWorldNode> first) {
		return WireFrame.shown(level, original.call(node, level), first.get());
	}
}

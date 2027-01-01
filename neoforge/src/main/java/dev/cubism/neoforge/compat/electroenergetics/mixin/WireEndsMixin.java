package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.clamp_meter.ClampMeterItem;
import com.george_vi.electroenergetics.content.linemans_stick.LinemansStickItem;
import com.george_vi.electroenergetics.content.linemans_stick.LinemansStickWireInteractionBehaviour;
import com.george_vi.electroenergetics.content.wire.attachments.AttachmentRemovalWireInteractionBehaviour;
import com.george_vi.electroenergetics.content.wire_spool.ChangeLengthWireInteractionBehaviour;
import com.george_vi.electroenergetics.content.wire_spool.ChangeLengthWirePacket;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.foundation.nodes.NodeConnectionPoint;
import com.george_vi.electroenergetics.simulation.infrastructure.WireLifetimeModule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import dev.cubism.neoforge.compat.electroenergetics.WireFrame;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What takes the two ends of a wire takes them in one frame. Between the stored places lies the distance of two faces. */
@Mixin({AttachmentRemovalWireInteractionBehaviour.class, ChangeLengthWireInteractionBehaviour.class, ChangeLengthWirePacket.class, ClampMeterItem.class, LinemansStickItem.class, LinemansStickWireInteractionBehaviour.class, WireLifetimeModule.class})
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

package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.simulation.infrastructure.ConnectionEntry;
import com.george_vi.electroenergetics.simulation.infrastructure.InfrastructureSavedData;
import com.george_vi.electroenergetics.simulation.infrastructure.WireSimulationState;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.electroenergetics.TurnedWires;
import dev.cubism.neoforge.compat.electroenergetics.WireFrame;
import dev.cubism.seam.SeamInteraction;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** What touches a wire is looked for around the place of that, so a wire over an edge is there for both faces, in the frame of each. */
@Mixin(WireSimulationState.class)
public abstract class WireSimulationStateMixin implements TurnedWires {
	@Shadow(remap = false)
	@Final
	private InfrastructureSavedData sd;
	@Shadow(remap = false)
	@Final
	private Long2ObjectMap<Map<InWorldNodeConnection, ConnectionEntry>> connectionsBySection;
	@Unique
	private final Map<InWorldNodeConnection, ConnectionEntry> cubism$turned = new HashMap<>();

	@WrapOperation(method = {"addConnection", "relocateConnection"}, at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/simulation/infrastructure/InfrastructureSavedData;getNodePosition(Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$endAcrossEdge(InfrastructureSavedData data, InWorldNode node, Operation<Vec3> original, @Local(argsOnly = true) InWorldNodeConnection wire) {
		return WireFrame.shown(data.level, original.call(data, node), wire.node1());
	}

	@WrapOperation(method = "addCatenaryConnection", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getBottomCenter()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$holderAcrossEdge(BlockPos holder, Operation<Vec3> original, @Local(argsOnly = true) InWorldNodeConnection wire) {
		return WireFrame.shown(this.sd.level, original.call(holder), wire.node1());
	}

	/** The upper wire starts at the top of its holder, which is another way on the next face. */
	@WrapOperation(method = "addCatenaryConnection", at = {
		@At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", ordinal = 2, target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;")
	})
	private Vec3 cubism$topAcrossEdge(Vec3 bottom, double x, double y, double z, Operation<Vec3> original, @Local(argsOnly = true) InWorldNodeConnection wire) {
		int[] m = AcrossEdges.motion(this.sd.level, wire.node2().sourcePos(), wire.node1().sourcePos());
		return m == null ? original.call(bottom, x, y, z) : bottom.add(SeamInteraction.rotate(m, new Vec3(x, y, z)));
	}

	@ModifyExpressionValue(method = {"addConnection", "addCatenaryConnection", "relocateConnection"}, at = @At(value = "NEW", target = "com/george_vi/electroenergetics/simulation/infrastructure/ConnectionEntry"))
	private ConnectionEntry cubism$alsoOnNextFace(ConnectionEntry entry, @Local(argsOnly = true) InWorldNodeConnection wire) {
		ConnectionEntry turned = TurnedWires.turned(this.sd, wire, entry);
		if (turned != null) {
			this.cubism$turned.put(wire, turned);
			for (long section : TurnedWires.sections(turned)) {
				this.connectionsBySection.computeIfAbsent(section, key -> new HashMap<>()).put(wire, turned);
			}
		}
		return entry;
	}

	@Inject(method = {"removeConnection", "relocateConnection"}, at = @At("HEAD"))
	private void cubism$goneFromNextFace(CallbackInfoReturnable<?> cir, @Local(argsOnly = true) InWorldNodeConnection wire) {
		ConnectionEntry turned = this.cubism$turned.remove(wire);
		if (turned == null) {
			return;
		}
		for (long section : TurnedWires.sections(turned)) {
			Map<InWorldNodeConnection, ConnectionEntry> wires = this.connectionsBySection.get(section);
			if (wires != null && wires.remove(wire, turned) && wires.isEmpty()) {
				this.connectionsBySection.remove(section);
			}
		}
	}

	@Override
	public Map<InWorldNodeConnection, ConnectionEntry> cubism$turned() {
		return this.cubism$turned;
	}
}

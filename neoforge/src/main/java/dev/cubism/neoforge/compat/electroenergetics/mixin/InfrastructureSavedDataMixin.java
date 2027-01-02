package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.simulation.infrastructure.InfrastructureSavedData;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.electroenergetics.WireFrame;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** What a removed wire drops lies under it. */
@Mixin(InfrastructureSavedData.class)
public abstract class InfrastructureSavedDataMixin {
	@Shadow(remap = false)
	public ServerLevel level;

	@WrapOperation(method = "removeConnection", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;sableSourcePos(Lnet/minecraft/world/level/Level;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$endAcrossEdge(InWorldNode node, Level level, Operation<BlockPos> original, @Local(argsOnly = true) InWorldNodeConnection wire) {
		return AcrossEdges.shown(level, original.call(node, level), original.call(wire.node1(), level));
	}

	@WrapOperation(method = "removeAndDropConnection", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/simulation/infrastructure/InfrastructureSavedData;getNodePositionOrCenter(Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$endAcrossEdge(InfrastructureSavedData data, InWorldNode node, Operation<Vec3> original, @Local(argsOnly = true) InWorldNodeConnection wire) {
		return WireFrame.shown(this.level, original.call(data, node), wire.node1());
	}
}

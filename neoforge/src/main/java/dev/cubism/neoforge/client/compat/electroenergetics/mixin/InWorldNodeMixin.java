package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The node under the crosshair. */
@Mixin(InWorldNode.class)
public abstract class InWorldNodeMixin {
	@ModifyVariable(method = "closestNode(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;FLnet/minecraft/world/phys/Vec3;)Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;", at = @At("HEAD"), argsOnly = true)
	private static Vec3 cubism$hitOnFaceOfNode(Vec3 hit, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		return AcrossEdges.shown(level, hit, Vec3.atCenterOf(pos));
	}

	@ModifyExpressionValue(method = "getHitNode", at = @At(value = "FIELD", target = "Lcom/george_vi/electroenergetics/client/ClientNodeData;position:Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$freeNodeWhereSeen(Vec3 pos) {
		return pos == null ? null : EdgePose.seen(pos);
	}
}

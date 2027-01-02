package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.RopeChains;
import net.liukrast.ropeways.world.level.ropeway.RopeConnectionHandler;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopeConnectionHandler.class, remap = false)
public abstract class RopeConnectionHandlerMixin {
	@WrapOperation(method = "plan", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private static double cubism$distanceOverEdge(BlockPos a, Vec3i b, Operation<Double> original, @Local(argsOnly = true) BlockGetter level) {
		return original.call(a, AcrossEdges.shown(level, new BlockPos(b), a));
	}

	@WrapOperation(method = "misaligned", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;toNode()Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"))
	private static RopeNode cubism$wheelOverEdge(RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) RopeConnectionHandler.Plan plan) {
		return EdgeRopes.turned(wheel.getWorld(), original.call(wheel), wheel.getPos(), plan.source().getPos());
	}

	/** Two bullwheels that both lie flat can share a rope, also when their faces are two. The sheaves at the edge turn it. */
	@WrapMethod(method = "sameDriverAxis")
	private static boolean cubism$axisOverEdge(BlockGetter level, RopeLinkBehaviour a, RopeLinkBehaviour b, Operation<Boolean> original) {
		RopeNode first = cubism$bullwheel(level, a);
		RopeNode second = first == null ? null : cubism$bullwheel(level, b);
		if (second == null || AcrossEdges.motion(level, second.pos(), first.pos()) == null) {
			return original.call(level, a, b);
		}
		Vec3 axis = first.axis();
		return Math.abs(axis.y * second.axis().y) > 0.999 || Math.abs(axis.dot(EdgeRopes.rotated(level, second.axis(), second.pos(), first.pos()))) > 0.999;
	}

	@Unique
	private static RopeNode cubism$bullwheel(BlockGetter level, RopeLinkBehaviour link) {
		return RopeChains.chain(level, link).stream().map(RopeLinkBehaviour::toNode).filter(RopeNode::driver).findFirst().orElse(null);
	}
}

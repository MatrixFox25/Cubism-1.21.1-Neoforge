package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.CircuitLevel;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.RopeCircuit;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.liukrast.ropeways.world.level.ropeway.RopewaySavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** A circuit has all its wheels in the frame of the first one. */
@Mixin(value = RopewaySavedData.class, remap = false)
public abstract class RopewaySavedDataMixin implements CircuitLevel {
	@Unique
	private static final String LOOP = "collectLoop(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Ljava/util/Set;)Ljava/util/List;";
	@Unique
	private Level cubism$level;

	@Override
	public Level cubism$level() {
		return this.cubism$level;
	}

	@ModifyReturnValue(method = "get", at = @At("RETURN"))
	private static RopewaySavedData cubism$ofLevel(RopewaySavedData data, @Local(argsOnly = true) ServerLevel level) {
		((RopewaySavedDataMixin) (Object) data).cubism$level = level;
		return data;
	}

	@WrapOperation(method = LOOP, at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;toNode()Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"))
	private static RopeNode cubism$wheelOverEdge(RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos first) {
		return EdgeRopes.turned(level, original.call(wheel), wheel.getPos(), first);
	}

	@WrapOperation(method = LOOP, at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;between(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Ljava/util/List;"))
	private static List<RopeNode> cubism$betweenOverEdge(BlockGetter level, RopeLinkBehaviour from, RopeLinkBehaviour to, Operation<List<RopeNode>> original, @Local(argsOnly = true) BlockPos first) {
		return EdgeRopes.turned(level, original.call(level, from, to), from.getPos(), first);
	}

	@WrapOperation(method = "acceptsNode", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeCircuit;accepts(Ljava/util/List;)Z"))
	private boolean cubism$changedWheelOverEdge(RopeCircuit circuit, List<RopeNode> nodes, Operation<Boolean> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) RopeNode changed) {
		BlockPos first = nodes.getFirst().pos();
		return original.call(circuit, nodes.stream().map(node -> node == changed ? EdgeRopes.turned(level, node, node.pos(), first) : node).toList());
	}

	@WrapOperation(method = "findRope(Lnet/minecraft/world/phys/Vec3;DLjava/util/Collection;)Lnet/liukrast/ropeways/world/level/ropeway/RopewaySavedData$RopeHit;",
		at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeCircuit;path()Lnet/liukrast/ropeways/world/level/ropeway/RopePath;"))
	private RopePath cubism$ropeOnFace(RopeCircuit circuit, Operation<RopePath> original, @Local(argsOnly = true) Vec3 pos) {
		return EdgeRopes.near(this.cubism$level, original.call(circuit), pos);
	}

	@WrapOperation(method = "wakeParked", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$parkedOnFace(RopePath path, double s, Operation<Vec3> original) {
		return original.call(EdgeRopes.at(this.cubism$level, path, s), s);
	}
}

package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.RopeChains;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The wheels around one, all on the face of that one. */
@Mixin(value = RopeChains.class, remap = false)
public abstract class RopeChainsMixin {
	@WrapOperation(method = {"buildWindow", "after"}, at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;toNode()Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"))
	private static RopeNode cubism$wheelOverEdge(RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) BlockGetter level, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return EdgeRopes.turned(level, original.call(wheel), wheel.getPos(), link.getPos());
	}

	@WrapOperation(method = "buildWindow", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;between(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Ljava/util/List;"))
	private static List<RopeNode> cubism$betweenOverEdge(BlockGetter level, RopeLinkBehaviour from, RopeLinkBehaviour to, Operation<List<RopeNode>> original, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return EdgeRopes.turned(level, original.call(level, from, to), from.getPos(), link.getPos());
	}

	@WrapOperation(method = "buildWindow", at = {
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;detachedPrev(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;detachedNext(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;")})
	private static RopeNode cubism$unloadedOverEdge(BlockGetter level, RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) RopeLinkBehaviour link) {
		RopeNode node = original.call(level, wheel);
		return node == null ? null : EdgeRopes.turned(level, node, wheel.getPos(), link.getPos());
	}

	/** A wheel in a chunk that is not loaded is known as its own face has it. */
	@ModifyReturnValue(method = {"detachedNext", "detachedPrev"}, at = @At("RETURN"))
	private static RopeNode cubism$unloadedOnFaceOfLink(RopeNode node, @Local(argsOnly = true) BlockGetter level, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return node == null ? null : EdgeRopes.turned(level, node, node.pos(), link.getPos());
	}

	@ModifyReturnValue(method = "before", at = @At("RETURN"))
	private static RopeNode cubism$beforeOverEdge(RopeNode node, @Local(argsOnly = true) BlockGetter level, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return node == null ? null : EdgeRopes.turned(level, node, link.getPrev(), link.getPos());
	}

	/** The printers of a rope hold it where they are, and can be on another face than its first wheel. */
	@WrapOperation(method = "between", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/PrinterPlacement;nodes(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Ljava/util/Map;)Ljava/util/List;"))
	private static List<RopeNode> cubism$printersOverEdge(Vec3 from, Vec3 to, Map<BlockPos, Direction.Axis> printers, Operation<List<RopeNode>> original, @Local(argsOnly = true) BlockGetter level) {
		BlockPos first = BlockPos.containing(from);
		Map<BlockPos, Direction.Axis> shown = new LinkedHashMap<>();
		Map<BlockPos, BlockPos> stored = new LinkedHashMap<>();
		printers.forEach((pos, axis) -> {
			BlockPos there = AcrossEdges.shown(level, pos, first);
			shown.put(there, EdgeRopes.rotated(level, axis, pos, first));
			stored.put(there, pos);
		});
		return original.call(from, AcrossEdges.shown(level, to, from), shown).stream().map(node -> new RopeNode(stored.get(node.pos()), node.center(), node.axis(),
			node.radius(), node.speedFactor(), node.driver(), node.sides(), node.cornerRadius(), node.virtual(), node.side())).toList();
	}
}

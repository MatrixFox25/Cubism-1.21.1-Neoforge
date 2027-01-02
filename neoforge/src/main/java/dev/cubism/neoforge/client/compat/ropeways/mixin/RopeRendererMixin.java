package dev.cubism.neoforge.client.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.client.renderer.blockentity.RopeRenderer;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.RopeGeometry;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;

/** A wheel draws the rope to the next one, and that can be on another face. */
@Mixin(value = RopeRenderer.class, remap = false)
public abstract class RopeRendererMixin {
	@WrapOperation(method = {"render", "entryDirection", "exitDirection"}, at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;wrap(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeGeometry$Wrap;"))
	private static RopeGeometry.Wrap cubism$wheelOverEdge(BlockGetter level, RopeLinkBehaviour wheel, Operation<RopeGeometry.Wrap> original, @Local(argsOnly = true) RopeLinkBehaviour link) {
		RopeGeometry.Wrap wrap = original.call(level, wheel);
		return wrap == null ? null : EdgeRopes.turned(level, wrap, wheel.getPos(), link.getPos());
	}

	@WrapOperation(method = "entryDirection", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;innerWraps(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Ljava/util/List;"))
	private static List<RopeGeometry.Wrap> cubism$betweenOverEdge(BlockGetter level, RopeLinkBehaviour wheel, Operation<List<RopeGeometry.Wrap>> original, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return original.call(level, wheel).stream().map(wrap -> EdgeRopes.turned(level, wrap, wheel.getPos(), link.getPos())).toList();
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;toNode()Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"))
	private static RopeNode cubism$axisOverEdge(RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) RopeLinkBehaviour link) {
		return EdgeRopes.turned(level, original.call(wheel), wheel.getPos(), link.getPos());
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/client/renderer/blockentity/RopeRenderer;exitDirection(Lnet/minecraft/world/level/Level;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;Lnet/liukrast/ropeways/world/level/ropeway/RopeGeometry$Wrap;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$onFromNextWheel(Level level, RopeLinkBehaviour next, RopeGeometry.Wrap wrap, Operation<Vec3> original, @Local(argsOnly = true) RopeLinkBehaviour link) {
		Vec3 way = original.call(level, next, EdgeRopes.turned(level, wrap, link.getPos(), next.getPos()));
		return way == null ? null : EdgeRopes.rotated(level, way, next.getPos(), link.getPos());
	}

	@ModifyArg(method = "inRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
	private static Vec3i cubism$nextOverEdge(Vec3i next, @Local(argsOnly = true) BlockEntity wheel) {
		return AcrossEdges.shown(wheel.getLevel(), new BlockPos(next), wheel.getBlockPos());
	}

	@ModifyArg(method = "tube", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isLoaded(Lnet/minecraft/core/BlockPos;)Z"))
	private static BlockPos cubism$loadedOverEdge(BlockPos pos, @Local(argsOnly = true) Level level) {
		return AcrossEdges.stored(level, pos);
	}

	@WrapOperation(method = "tube", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$lightOverEdge(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		return FaceLightmaps.tag(original.call(level, stored), stored);
	}
}

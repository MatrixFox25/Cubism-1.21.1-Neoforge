package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.RopeConnectionHandler;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopeConnectionHandler.Plan.class, remap = false)
public abstract class RopeConnectionPlanMixin {
	@Shadow
	@Final
	private RopeLinkBehaviour source;

	@WrapOperation(method = "ends", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;toNode()Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"))
	private RopeNode cubism$wheelOverEdge(RopeLinkBehaviour wheel, Operation<RopeNode> original, @Local(argsOnly = true) BlockGetter level) {
		return EdgeRopes.turned(level, original.call(wheel), wheel.getPos(), this.source.getPos());
	}

	@WrapOperation(method = "ends", at = {
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;before(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;after(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeNode;")})
	private RopeNode cubism$nextWheelOverEdge(BlockGetter level, RopeLinkBehaviour link, Operation<RopeNode> original) {
		RopeNode node = original.call(level, link);
		return node == null ? null : EdgeRopes.turned(level, node, link.getPos(), this.source.getPos());
	}
}

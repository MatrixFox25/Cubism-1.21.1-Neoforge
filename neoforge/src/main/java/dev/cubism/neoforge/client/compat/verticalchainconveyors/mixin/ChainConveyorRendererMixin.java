package dev.cubism.neoforge.client.compat.verticalchainconveyors.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRenderer;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The guard on a wheel points along the chain as it shows, not to where the other wheel is stored. */
@Mixin(value = ChainConveyorRenderer.class, priority = 1100, remap = false)
public abstract class ChainConveyorRendererMixin {
	@WrapOperation(method = "@cubism:handler(vccRenderChains)", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorRenderer;vccOrientGuard(Lnet/createmod/catnip/render/SuperByteBuffer;Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;)V"))
	private void cubism$guardOverEdge(SuperByteBuffer guard, Direction facing, BlockPos connection, Operation<Void> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor) {
		original.call(guard, facing, EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection));
	}

	@WrapOperation(method = "@cubism:handler(vccRenderChains)", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$middleOverEdge(Vec3 center, double x, double y, double z, Operation<Vec3> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor, @Local(ordinal = 0) BlockPos connection) {
		BlockPos way = EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection);
		return original.call(center, way.getX() / 2.0, way.getY() / 2.0, way.getZ() / 2.0);
	}
}

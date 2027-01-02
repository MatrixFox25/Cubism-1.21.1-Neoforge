package dev.cubism.neoforge.client.compat.createmoreconveyor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRenderer;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The middle of a chain, for the distance from which it is drawn with less detail. */
@Mixin(value = ChainConveyorRenderer.class, priority = 1100, remap = false)
public abstract class ChainConveyorRendererMixin {
	@WrapOperation(method = "@cubism:handler(cmc$renderConnectorChains)", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$middleOverEdge(Vec3 center, double x, double y, double z, Operation<Vec3> original, @Local(argsOnly = true) ChainConveyorBlockEntity conveyor, @Local(ordinal = 0) BlockPos connection) {
		BlockPos way = EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), connection);
		return original.call(center, way.getX() / 2.0, way.getY() / 2.0, way.getZ() / 2.0);
	}
}

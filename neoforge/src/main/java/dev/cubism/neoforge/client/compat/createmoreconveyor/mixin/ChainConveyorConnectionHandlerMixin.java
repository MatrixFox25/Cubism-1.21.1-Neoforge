package dev.cubism.neoforge.client.compat.createmoreconveyor.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** As the mixin for Create, for the form that More Conveyor gives the check of a chain. */
@Mixin(value = ChainConveyorConnectionHandler.class, priority = 1100, remap = false)
public abstract class ChainConveyorConnectionHandlerMixin {
	@Shadow
	private static BlockPos firstPos;

	@WrapOperation(method = "@cubism:handler(cmc$distanceBetween)", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distToCenterSqr(DDD)D"))
	private static double cubism$lengthOverEdge(BlockPos pos, double x, double y, double z, Operation<Double> original) {
		return pos.distSqr(AcrossEdges.shown(Minecraft.getInstance().level, BlockPos.containing(x, y, z), pos));
	}

	@WrapOperation(method = "@cubism:handler(cmc$validateConnector)", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atLowerCornerOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$steepOverEdge(Vec3i connection, Operation<Vec3> original) {
		BlockPos way = new BlockPos(connection);
		boolean over = EdgeChain.over(Minecraft.getInstance().level, firstPos, way);
		return over ? original.call(EdgeChain.way(Minecraft.getInstance().level, firstPos, way)).multiply(1.0, 0.0, 1.0) : original.call(connection);
	}

	@WrapOperation(method = "@cubism:handler(cmc$validateConnector)", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$costOverEdge(BlockPos connection, Operation<Integer> original) {
		return original.call(EdgeChain.way(Minecraft.getInstance().level, firstPos, connection));
	}
}

package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorConnectionHandler;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeChain;
import net.createmod.catnip.outliner.Outline;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChainConveyorConnectionHandler.class)
public abstract class ChainConveyorConnectionHandlerMixin {
	@Shadow
	private static BlockPos firstPos;

	@WrapOperation(method = "validateAndConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private static boolean cubism$closeOverEdge(BlockPos pos, Vec3i first, double distance, Operation<Boolean> original) {
		return original.call(pos, AcrossEdges.shown(Minecraft.getInstance().level, new BlockPos(first), pos), distance);
	}

	/** The wheels of two faces stand across each other, so a chain between them is steep for at least one of them. */
	@WrapOperation(method = "validateAndConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atLowerCornerOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$steepOverEdge(Vec3i connection, Operation<Vec3> original) {
		BlockPos way = new BlockPos(connection);
		boolean over = EdgeChain.over(Minecraft.getInstance().level, firstPos, way);
		return over ? original.call(EdgeChain.way(Minecraft.getInstance().level, firstPos, way)).multiply(1.0, 0.0, 1.0) : original.call(connection);
	}

	@WrapOperation(method = "validateAndConnect", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$costOverEdge(BlockPos connection, Operation<Integer> original) {
		return original.call(EdgeChain.way(Minecraft.getInstance().level, firstPos, connection));
	}

	@ModifyExpressionValue(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$chainWhereSeen(Vec3 center) {
		return EdgePose.seen(center);
	}

	@WrapOperation(method = "highlightConveyor", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/outliner/Outliner;showLine(Ljava/lang/Object;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/createmod/catnip/outliner/Outline$OutlineParams;"))
	private static Outline.OutlineParams cubism$wheelWhereSeen(Outliner outliner, Object key, Vec3 from, Vec3 to, Operation<Outline.OutlineParams> original) {
		return original.call(outliner, key, EdgePose.seen(from), EdgePose.seen(to));
	}
}

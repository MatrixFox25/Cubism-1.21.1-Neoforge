package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.packagePort.PackagePortTargetSelectionHandler;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.createmod.catnip.outliner.Outline;
import net.createmod.catnip.outliner.Outliner;
import net.createmod.catnip.theme.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PackagePortTargetSelectionHandler.class)
public abstract class PackagePortTargetSelectionHandlerMixin {
	/** A frogport reaches as far over the edge, and only up as its own face has it. */
	@WrapMethod(method = "validateDiff")
	private static String cubism$reachOverEdge(Vec3 target, BlockPos port, Operation<String> original) {
		return original.call(CubeTracks.shown(AcrossEdges.layout(Minecraft.getInstance().level), target, Vec3.atCenterOf(port)), port);
	}

	@WrapMethod(method = "animateConnection")
	private static void cubism$lineWhereSeen(Minecraft minecraft, Vec3 source, Vec3 target, Color color, Operation<Void> original) {
		original.call(minecraft, EdgePose.seen(source), EdgePose.seen(target), color);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/outliner/Outliner;chaseAABB(Ljava/lang/Object;Lnet/minecraft/world/phys/AABB;)Lnet/createmod/catnip/outliner/Outline$OutlineParams;"))
	private static Outline.OutlineParams cubism$boxWhereSeen(Outliner outliner, Object key, AABB box, Operation<Outline.OutlineParams> original) {
		return original.call(outliner, key, EdgePose.seen(box));
	}
}

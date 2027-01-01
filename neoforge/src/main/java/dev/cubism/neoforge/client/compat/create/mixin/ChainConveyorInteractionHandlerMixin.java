package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorInteractionHandler;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorShape;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The player points at the chains of all faces in reach. Each is tested in the frame of its conveyor. */
@Mixin(value = ChainConveyorInteractionHandler.class, priority = 1100)
public abstract class ChainConveyorInteractionHandlerMixin {
	@Shadow
	public static BlockPos selectedLift;

	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorShape;intersect(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$eyeOnFace(ChainConveyorShape shape, Vec3 from, Vec3 to, Operation<Vec3> original, @Local(ordinal = 1) BlockPos lift) {
		var layout = AcrossEdges.layout(Minecraft.getInstance().level);
		Vec3 corner = Vec3.atLowerCornerOf(lift);
		return original.call(shape, CubeTracks.shown(layout, from.add(corner), corner).subtract(corner), CubeTracks.shown(layout, to.add(corner), corner).subtract(corner));
	}

	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$distanceWhereSeen(Vec3 hit, Vec3 eye, Operation<Double> original) {
		return original.call(CubeTracks.shown(AcrossEdges.layout(Minecraft.getInstance().level), hit, eye), eye);
	}

	@ModifyExpressionValue(method = "clientTick", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorShape;getVec(Lnet/minecraft/core/BlockPos;F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$pointWhereSeen(Vec3 point) {
		return EdgePose.seen(point);
	}

	/** Sable has its own form of this method, so the pose is turned around the whole of it. */
	@WrapMethod(method = "drawCustomBlockSelection")
	private static void cubism$outlineWhereSeen(PoseStack pose, MultiBufferSource buffer, Vec3 camera, Operation<Void> original) {
		pose.pushPose();
		if (selectedLift != null && EdgePose.to(pose, Minecraft.getInstance().level, camera, selectedLift)) {
			pose.translate(camera.x - selectedLift.getX(), camera.y - selectedLift.getY(), camera.z - selectedLift.getZ());
		}
		original.call(pose, buffer, camera);
		pose.popPose();
	}
}

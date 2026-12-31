package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.track.TrackTargetingClient;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.Translate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrackTargetingClient.class)
public abstract class TrackTargetingClientMixin {
	@Shadow
	static BlockPos lastHovered;

	/** The track that the player picked for a station stays marked, also from the next face. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/lib/transform/PoseTransformStack;translate(Lnet/minecraft/world/phys/Vec3;)Ldev/engine_room/flywheel/lib/transform/Translate;"))
	private static Translate<?> cubism$markWhereSeen(PoseTransformStack stack, Vec3 way, Operation<Translate<?>> original, @Local(argsOnly = true) PoseStack pose, @Local(argsOnly = true) Vec3 camera) {
		return EdgePose.to(pose, Minecraft.getInstance().level, camera, lastHovered) ? stack : original.call(stack, way);
	}
}

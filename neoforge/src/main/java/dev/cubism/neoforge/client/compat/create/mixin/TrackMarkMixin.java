package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.observer.TrackObserverRenderer;
import com.simibubi.create.content.trains.signal.SignalRenderer;
import com.simibubi.create.content.trains.station.StationRenderer;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.engine_room.flywheel.lib.transform.PoseTransformStack;
import dev.engine_room.flywheel.lib.transform.Translate;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The mark of a station or signal lies on its track, which can be on the next face. */
@Mixin({StationRenderer.class, SignalRenderer.class, TrackObserverRenderer.class})
public abstract class TrackMarkMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/lib/transform/PoseTransformStack;translate(Lnet/minecraft/core/Vec3i;)Ldev/engine_room/flywheel/lib/transform/Translate;"))
	private Translate<?> cubism$markOverEdge(PoseTransformStack stack, Vec3i way, Operation<Translate<?>> original, @Local(argsOnly = true) PoseStack pose, @Local(ordinal = 0) BlockPos pos) {
		return EdgePose.to(pose, Minecraft.getInstance().level, Vec3.atLowerCornerOf(pos), pos.offset(way)) ? stack : original.call(stack, way);
	}
}

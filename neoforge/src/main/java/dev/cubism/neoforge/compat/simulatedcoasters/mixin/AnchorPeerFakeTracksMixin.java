package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.silvergold.simulatedcoasters.track.anchor.AnchorPeerFakeTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The blocks that stand for a track are one in each column under it, so each face finds them in its own frame. */
@Mixin(value = AnchorPeerFakeTracks.class, remap = false)
public abstract class AnchorPeerFakeTracksMixin {
	@WrapMethod(method = "manageFakeTracksAlong")
	private static void cubism$onEachFace(ServerLevel level, BezierConnection curve, boolean remove, Operation<Void> original) {
		original.call(level, curve, remove);
		BezierConnection next = curve.isPrimary() ? EdgeCoasters.fromTheNextFace(level, curve) : null;
		if (next != null) {
			original.call(level, next, remove);
		}
	}

	@WrapOperation(method = "manageFakeTracksAlong", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;isLoaded(Lnet/minecraft/core/BlockPos;)Z"))
	private static boolean cubism$onThisFace(ServerLevel level, BlockPos pos, Operation<Boolean> original) {
		return original.call(level, pos) && !EdgeCoasters.pastEdge(level, pos);
	}
}

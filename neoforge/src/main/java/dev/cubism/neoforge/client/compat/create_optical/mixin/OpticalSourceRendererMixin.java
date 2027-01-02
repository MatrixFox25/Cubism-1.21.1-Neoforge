package dev.cubism.neoforge.client.compat.create_optical.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.lpcamors.optical.renderers.OpticalSourceRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A beam ends at the surface of a block, which the next face has turned. */
@Mixin(OpticalSourceRenderer.class)
public abstract class OpticalSourceRendererMixin {
	@WrapOperation(method = "renderLaserBeam", at = @At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/IBeamReceiver;getLaserIrradiatedFaceOffsetVar(Lnet/minecraft/core/Direction;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$surfaceAcrossEdge(Direction way, BlockPos pos, Level level, Operation<Vec3> original, @Local(argsOnly = true) GenericOpticalSourceBlockEntity source) {
		BlockPos real = AcrossEdges.real(level, pos);
		int[] back = AcrossEdges.motion(level, real, source.getBlockPos());
		if (back == null) {
			return original.call(way, pos, level);
		}
		return SeamInteraction.rotate(back, original.call(AcrossEdges.turn(level, source.getBlockPos(), real, way), real, level));
	}
}

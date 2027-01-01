package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.wire_spool.WireApplyingBehaviour;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The wire that the player is about to place. */
@Mixin(WireApplyingBehaviour.class)
public abstract class WireApplyingBehaviourMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private static double cubism$lengthAcrossEdge(BlockPos from, Vec3i to, Operation<Double> original) {
		return original.call(from, AcrossEdges.shown(Minecraft.getInstance().level, new BlockPos(to), from));
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/QuadraticWireHelper;cablePoints(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;F)Ljava/util/List;"))
	private static List<Vec3> cubism$previewAcrossEdge(Vec3 from, Vec3 to, float sag, Operation<List<Vec3>> original) {
		return original.call(AcrossEdges.shown(Minecraft.getInstance().level, from, to), to, sag);
	}
}

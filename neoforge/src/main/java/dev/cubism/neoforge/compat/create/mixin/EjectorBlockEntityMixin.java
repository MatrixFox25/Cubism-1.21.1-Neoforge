package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.depot.EjectorBlockEntity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * An ejector throws in the frame of its face, and its target there can stand for a depot of the next one. The item hits
 * the blocks of the next face as they show. A plain ray went through each block that cannot turn, such as a depot.
 */
@Mixin(EjectorBlockEntity.class)
public abstract class EjectorBlockEntityMixin {
	@WrapOperation(method = "scanTrajectoryForObstacles", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
	private BlockHitResult cubism$hitAcrossEdge(Level level, ClipContext context, Operation<BlockHitResult> original) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null ? original.call(level, context) : SeamInteraction.clip(level, layout, context);
	}
}

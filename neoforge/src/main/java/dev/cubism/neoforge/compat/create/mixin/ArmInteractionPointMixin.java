package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmAngleTarget;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** An arm keeps the stored places of its machines, which work across an edge as they are. It reaches for them where they show. */
@Mixin(ArmInteractionPoint.class)
public abstract class ArmInteractionPointMixin {
	@Shadow
	@Final
	protected Level level;

	@Shadow
	@Final
	protected BlockPos pos;

	@WrapOperation(method = "getTargetAngles", at = @At(value = "NEW", target = "(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction;Z)Lcom/simibubi/create/content/kinetics/mechanicalArm/ArmAngleTarget;"))
	private ArmAngleTarget cubism$reachOverEdge(BlockPos arm, Vec3 target, Direction claw, boolean ceiling, Operation<ArmAngleTarget> original) {
		int[] m = AcrossEdges.motion(this.level, this.pos, arm);
		return m == null ? original.call(arm, target, claw, ceiling) : original.call(arm, SeamInteraction.move(m, target), SeamInteraction.rotate(m, claw), ceiling);
	}
}

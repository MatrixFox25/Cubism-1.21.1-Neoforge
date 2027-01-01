package dev.cubism.neoforge.client.compat.create.mixin;

import dev.cubism.neoforge.client.compat.create.EdgePose;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** An outline at the stored place of a block of another face was far from it. What add-ons mark goes where the player sees it. */
@Mixin(Outliner.class)
public abstract class OutlinerMixin {
	@ModifyVariable(method = {"showLine", "endChasingLine"}, at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private Vec3 cubism$startWhereSeen(Vec3 start) {
		return EdgePose.seen(start);
	}

	@ModifyVariable(method = {"showLine", "endChasingLine"}, at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private Vec3 cubism$endWhereSeen(Vec3 end) {
		return EdgePose.seen(end);
	}

	@ModifyVariable(method = {"showAABB*", "chaseAABB"}, at = @At("HEAD"), argsOnly = true)
	private AABB cubism$boxWhereSeen(AABB box) {
		return EdgePose.seen(box);
	}
}

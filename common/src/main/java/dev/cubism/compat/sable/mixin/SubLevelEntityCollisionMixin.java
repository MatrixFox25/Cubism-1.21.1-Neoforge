package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Over an edge a level deck leans by up to 45 degrees in the frame of the face. Sable takes a surface that leans by more
 * than 40 degrees for a wall, so all on the deck lost their ground in the middle of a crossing.
 */
@Mixin(value = SubLevelEntityCollision.class, remap = false)
public abstract class SubLevelEntityCollisionMixin {
	private static final double EDGE_MIN_DOT = Math.cos(Math.toRadians(50.0));

	@ModifyExpressionValue(
		method = "collide",
		at = @At(value = "FIELD", target = "Ldev/ryanhcode/sable/sublevel/entity_collision/SubLevelCollisionConstants;VERTICAL_COLLISION_MIN_DOT:D")
	)
	private static double cubism$deckOverEdge(double minDot, @Local(argsOnly = true) Entity entity) {
		SeamLayout layout = SeamLayout.of(entity.level());
		return layout != null && layout.gravity.airGravity(entity.getX(), entity.getY(), entity.getZ()) != null ? EDGE_MIN_DOT : minDot;
	}
}

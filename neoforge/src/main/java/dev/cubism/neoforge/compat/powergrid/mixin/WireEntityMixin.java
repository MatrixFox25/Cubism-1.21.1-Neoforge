package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.patryk3211.powergrid.electricity.wire.WireEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A bare wire shocks who touches it on either face. */
@Mixin(WireEntity.class)
public abstract class WireEntityMixin extends Entity {
	private WireEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntitiesOfClass(Ljava/lang/Class;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
	private List<LivingEntity> cubism$touchedAcrossEdge(Level level, Class<LivingEntity> type, AABB box, Predicate<LivingEntity> touches, Operation<List<LivingEntity>> original) {
		SeamLayout layout = AcrossEdges.layout(level);
		if (layout == null || !this.cubism$reachesEdge(layout, box)) {
			return original.call(level, type, box, touches);
		}
		double x = this.getX();
		double z = this.getZ();
		Predicate<LivingEntity> touchesShown = entity -> {
			boolean moved = SeamInteraction.showAt(layout, entity, x, z);
			try {
				return touches.test(entity);
			} finally {
				if (moved) {
					SeamInteraction.showBack(layout, entity, x, z);
				}
			}
		};
		return SeamInteraction.acrossSeams(layout, x, z, box, area -> original.call(level, type, area, touchesShown));
	}

	/** Most wires are far from an edge, and look for who touches them each tick. */
	@Unique
	private boolean cubism$reachesEdge(SeamLayout layout, AABB box) {
		int face = SeamInteraction.regionFace(layout, this.getX(), this.getZ());
		return face >= 0 && Math.max(layout.pastWedge(face, box.minX, box.minY, box.minZ), layout.pastWedge(face, box.maxX, box.minY, box.maxZ)) > -1.0;
	}
}

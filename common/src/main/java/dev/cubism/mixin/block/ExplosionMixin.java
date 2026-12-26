package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * An explosion next to a seam hurts and pushes the entities that show across it. Those entities move into the region of
 * the explosion while it runs, and move back with the push turned into their own region. Blocks across the seam break
 * through the server reads and writes of {@link LevelMixin}.
 */
@Mixin(Explosion.class)
public abstract class ExplosionMixin {
	@Shadow @Final private Level level;
	@Shadow @Final private double x;
	@Shadow @Final private double y;
	@Shadow @Final private double z;
	@Shadow @Final private Map<Player, Vec3> hitPlayers;
	@Unique private final List<Entity> cubism$shown = new ArrayList<>();

	@WrapOperation(
		method = "explode",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;")
	)
	private List<Entity> cubism$entitiesAcrossSeams(Level level, Entity except, AABB box, Operation<List<Entity>> original) {
		SeamLayout layout = SeamLayout.of(level);
		if (layout == null) {
			return original.call(level, except, box);
		}
		List<Entity> found = SeamInteraction.acrossSeams(layout, this.x, this.z, box, area -> original.call(level, except, area));
		for (Entity entity : found) {
			if (SeamInteraction.showAt(layout, entity, this.x, this.z)) {
				this.cubism$shown.add(entity);
			}
		}
		return found;
	}

	@WrapMethod(method = "explode")
	private void cubism$moveBack(Operation<Void> original) {
		try {
			original.call();
		} finally {
			SeamLayout layout = SeamLayout.of(this.level);
			for (Entity entity : this.cubism$shown) {
				Vec3 push = entity instanceof Player player ? this.hitPlayers.get(player) : null;
				SeamInteraction.showBack(layout, entity, this.x, this.z);
				if (push != null) {
					this.hitPlayers.put((Player) entity, SeamInteraction.turnIntoRegionOf(layout, push, this.x, this.z, entity.getX(), entity.getZ()));
				}
			}
			this.cubism$shown.clear();
		}
	}
}

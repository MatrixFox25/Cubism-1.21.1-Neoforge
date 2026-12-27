package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The picked up item flies from where it was drawn to the player. An item across a seam is stored in another region,
 * so it flew through the storage between the regions and was not seen. It starts at its place in the region of the
 * player.
 */
@Mixin(ItemPickupParticle.class)
public abstract class ItemPickupParticleMixin {
	@Shadow @Final private Entity itemEntity;
	@Shadow @Final private Entity target;

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getX()D"))
	private double cubism$startX(double x) {
		return this.cubism$start().x;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getY()D"))
	private double cubism$startY(double y) {
		return this.cubism$start().y;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getZ()D"))
	private double cubism$startZ(double z) {
		return this.cubism$start().z;
	}

	@Unique
	private Vec3 cubism$start() {
		SeamLayout layout = SeamLayout.of(this.target.level());
		return layout == null ? this.itemEntity.position() : SeamInteraction.intoRegionOf(layout, this.itemEntity.position(), this.target.getX(), this.target.getZ());
	}
}

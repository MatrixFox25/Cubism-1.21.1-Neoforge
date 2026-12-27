package dev.cubism.client.mixin.player;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CubeFlight;
import net.minecraft.client.model.ElytraModel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The elytra opens by how steeply the player falls, which the local player reads in the air frame of {@link CubeFlight}. */
@Mixin(ElytraModel.class)
public abstract class ElytraAnimationStateMixin {
	@WrapOperation(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$glideInAirFrame(LivingEntity entity, Operation<Vec3> original) {
		Vec3 movement = original.call(entity);
		return entity instanceof LocalPlayer player ? CubeFlight.inAirFrame(player, movement) : movement;
	}
}

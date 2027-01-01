package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.travel.TravelManager;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import java.util.Set;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player can leave the tube on the face of the block before the last one. */
@Mixin(value = TravelManager.class, remap = false)
public abstract class TravelManagerMixin {
	@WrapOperation(method = "finishTravel(Lcom/pedrorok/hypertube/core/travel/EndTravelData;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"))
	private static boolean cubism$leaveOverEdge(LivingEntity entity, ServerLevel level, double x, double y, double z, Set<RelativeMovement> relative, float yRot, float xRot, Operation<Boolean> original) {
		Vec3 end = entity instanceof Player ? EdgeTubes.feet(level, new Vec3(x, y, z), entity.position()) : new Vec3(x, y, z);
		return original.call(entity, level, end.x, end.y, end.z, relative, yRot, xRot);
	}

	@WrapOperation(method = "finishTravel(Lcom/pedrorok/hypertube/core/travel/EndTravelData;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V"))
	private static void cubism$flyOutOverEdge(LivingEntity entity, Vec3 motion, Operation<Void> original, @Local(ordinal = 1) Vec3 end) {
		original.call(entity, EdgeTubes.turn(entity.level(), end, entity.position(), motion));
	}
}

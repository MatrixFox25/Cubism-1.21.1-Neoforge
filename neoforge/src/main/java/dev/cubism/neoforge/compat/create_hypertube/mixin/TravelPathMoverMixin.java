package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.travel.TravelPathMover;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The server moves a rider along the points of the path, which can change the face between two of them. */
@Mixin(value = TravelPathMover.class, remap = false)
public abstract class TravelPathMoverMixin {
	@Shadow
	private Vec3 currentStart;
	@Shadow
	private Vec3 currentEnd;

	@WrapOperation(method = "tickEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$stepOverEdge(Vec3 start, Vec3 end, Operation<Double> original, @Local(argsOnly = true) LivingEntity entity) {
		this.currentStart = EdgeTubes.feet(entity.level(), start, end);
		return original.call(this.currentStart, end);
	}

	/** A player crosses an edge on its own client, so the server keeps it on the face that it is on. */
	@WrapOperation(method = "tickEntity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;moveTo(DDD)V"))
	private void cubism$rideOverEdge(LivingEntity entity, double x, double y, double z, Operation<Void> original) {
		Vec3 feet = new Vec3(x, y, z);
		if (entity instanceof Player) {
			feet = EdgeTubes.feet(entity.level(), feet, entity.position());
		}
		original.call(entity, feet.x, feet.y, feet.z);
	}

	@WrapOperation(method = "tickEntity", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/travel/TravelPathMover;handleEntityDirection(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/Vec3;)V"))
	private void cubism$lookOverEdge(LivingEntity entity, Vec3 way, Operation<Void> original) {
		original.call(entity, EdgeTubes.turn(entity.level(), this.currentEnd, entity.position(), way));
	}
}

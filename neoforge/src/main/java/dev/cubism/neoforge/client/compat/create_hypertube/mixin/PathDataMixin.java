package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pedrorok.hypertube.core.travel.client.ClientTravelPathMover;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The client moves each rider along the same points. The player of this client crosses an edge by the rule of every player, a
 * bit past it, so it rides on the face that it is on. All others go to the face of each point.
 */
@Mixin(value = ClientTravelPathMover.PathData.class, remap = false)
public abstract class PathDataMixin {
	@Shadow
	private Vec3 currentLogicalPos;
	@Shadow
	private boolean clientPlayer;

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$stepOverEdge(Vec3 start, Vec3 end, Operation<Double> original) {
		return original.call(EdgeTubes.feet(Minecraft.getInstance().level, start, end), end);
	}

	@WrapOperation(method = "pointAt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;lerp(Lnet/minecraft/world/phys/Vec3;D)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$rideOverEdge(Vec3 start, Vec3 end, double part, Operation<Vec3> original) {
		return original.call(EdgeTubes.feet(Minecraft.getInstance().level, start, end), end, part);
	}

	@WrapOperation(method = "getCurrentDirection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$wayOverEdge(Vec3 now, Vec3 before, Operation<Vec3> original) {
		return original.call(now, EdgeTubes.feet(Minecraft.getInstance().level, before, now));
	}

	@WrapOperation(method = "getCurrentVelocity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$speedOverEdge(Vec3 before, Vec3 now, Operation<Double> original) {
		return original.call(EdgeTubes.feet(Minecraft.getInstance().level, before, now), now);
	}

	@ModifyReturnValue(method = "getCurrentDirection", at = @At("RETURN"))
	private Vec3 cubism$wayOfPlayer(Vec3 way) {
		Minecraft minecraft = Minecraft.getInstance();
		return this.clientPlayer ? EdgeTubes.turn(minecraft.level, this.currentLogicalPos, minecraft.player.position(), way) : way;
	}

	@ModifyReturnValue(method = "getRenderPosition", at = @At("RETURN"))
	private Vec3 cubism$placeOfPlayer(Vec3 feet) {
		Minecraft minecraft = Minecraft.getInstance();
		return this.clientPlayer ? EdgeTubes.feet(minecraft.level, feet, minecraft.player.position()) : feet;
	}

	@WrapOperation(method = "handleActionPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getOnPos()Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$blockOverEdge(LivingEntity entity, Operation<BlockPos> original) {
		return AcrossEdges.stored(entity.level(), original.call(entity));
	}
}

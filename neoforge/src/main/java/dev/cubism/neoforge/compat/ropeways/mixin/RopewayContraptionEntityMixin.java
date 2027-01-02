package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.compat.create.ClientRider;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.liukrast.ropeways.world.entity.RopewayContraptionEntity;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A cabin hangs on the face that its rope goes over. Down turns there, so the cabin swings about its grip when it comes over an edge. */
@Mixin(value = RopewayContraptionEntity.class, remap = false)
public abstract class RopewayContraptionEntityMixin extends AbstractContraptionEntity {
	@Shadow
	private RopePath[] paths;
	@Shadow
	private Vec3[] ropeDirections;
	@Shadow
	private Vec3[] prevRopeDirections;
	@Shadow
	private float yaw;
	@Shadow
	private float prevYaw;
	/** Where the rope held the cabin last. */
	@Unique
	private Vec3 cubism$grip;

	private RopewayContraptionEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@WrapOperation(method = {"follow", "trackRopeDirections"}, at = {
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;heading(D)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;direction(D)Lnet/minecraft/world/phys/Vec3;")})
	private Vec3 cubism$ropeOnFace(RopePath path, double at, Operation<Vec3> original, @Local(argsOnly = true) double[] s) {
		return original.call(this.cubism$onFace(path, s[0]), at);
	}

	/** Both ropes of a cabin are taken on the face that the first one goes over. */
	@Unique
	private RopePath cubism$onFace(RopePath path, double s) {
		RopePath first = EdgeRopes.at(this.level(), this.paths[0], s);
		return path == this.paths[0] ? first : EdgeRopes.near(this.level(), path, first.point(s));
	}

	@WrapOperation(method = "keepHeadingContinuous", at = {
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;heading(D)Lnet/minecraft/world/phys/Vec3;")})
	private Vec3 cubism$changedRopeOnFace(RopePath path, double at, Operation<Vec3> original, @Local(argsOnly = true) double s) {
		return original.call(this.cubism$onFace(path, s), at);
	}

	@WrapOperation(method = "keepHeadingContinuous", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;closest(Lnet/minecraft/world/phys/Vec3;D)D"))
	private double cubism$oldRopeOnFace(RopePath old, Vec3 pos, double reach, Operation<Double> original) {
		return original.call(EdgeRopes.near(this.level(), old, pos), pos, reach);
	}

	@WrapOperation(method = "park", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$parkOnFace(RopePath path, double s, Operation<Vec3> original) {
		return original.call(EdgeRopes.at(this.level(), path, s), s);
	}

	@ModifyReturnValue(method = "follow", at = @At("RETURN"))
	private Vec3 cubism$overEdge(Vec3 target, @Local(argsOnly = true) double[] s) {
		Vec3 last = this.cubism$grip;
		Vec3 grip = EdgeRopes.at(this.level(), this.paths[0], s[0]).point(s[0]);
		this.cubism$grip = grip;
		int[] m = last == null ? null : AcrossEdges.motion(this.level(), last, grip);
		if (m == null) {
			return target;
		}
		SeamLayout layout = AcrossEdges.layout(this.level());
		int to = SeamInteraction.regionFace(layout, grip.x, grip.z);
		for (Entity rider : this.getIndirectPassengers()) {
			if (!(rider instanceof Player)) {
				float yaw = SeamCrossing.turned(layout, rider, to).yRot();
				rider.setYRot(yaw);
				rider.setYHeadRot(yaw);
				rider.setYBodyRot(yaw);
			}
		}
		// The grip goes on where it was. All else has swung about it.
		Vec3 before = target.add(SeamInteraction.move(m, last)).subtract(grip);
		this.setPos(before);
		this.xo = this.xOld = before.x;
		this.yo = this.yOld = before.y;
		this.zo = this.zOld = before.z;
		this.prevYaw = this.yaw;
		if (this.level().isClientSide()) {
			this.prevRopeDirections = this.ropeDirections.clone();
			ClientRider.carriedAcross(this, SeamInteraction.regionFace(layout, last.x, last.z), to);
		}
		return target;
	}
}

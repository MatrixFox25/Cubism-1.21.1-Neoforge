package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.SeamInteraction;
import java.util.HashMap;
import java.util.Map;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BezierConnection.class)
public abstract class BezierConnectionMixin implements EdgeCurve {
	@Unique
	private static final String CUBISM$MOTION = "CubismOverEdge";

	@Shadow
	@Final
	public Couple<BlockPos> bePositions;

	@Unique
	private int @Nullable [] cubism$motion;

	@Unique
	private int @Nullable [] cubism$back;

	@Override
	public int @Nullable [] cubism$motion() {
		return this.cubism$motion;
	}

	@Override
	public void cubism$motion(int @Nullable [] motion) {
		this.cubism$motion = motion;
		this.cubism$back = EdgeCurve.inverse(motion);
	}

	@WrapOperation(method = {"resolve", "getPosition", "incrementT", "getNormal"}, at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;starts:Lnet/createmod/catnip/data/Couple;"))
	private Couple<Vec3> cubism$startsInOneFrame(BezierConnection curve, Operation<Couple<Vec3>> original) {
		Couple<Vec3> starts = original.call(curve);
		return this.cubism$back == null ? starts : Couple.create(starts.getFirst(), SeamInteraction.move(this.cubism$back, starts.getSecond()));
	}

	@WrapOperation(method = {"resolve", "getNormal"}, at = {
		@At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;axes:Lnet/createmod/catnip/data/Couple;"),
		@At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/BezierConnection;normals:Lnet/createmod/catnip/data/Couple;")
	})
	private Couple<Vec3> cubism$waysInOneFrame(BezierConnection curve, Operation<Couple<Vec3>> original) {
		Couple<Vec3> ways = original.call(curve);
		return this.cubism$back == null ? ways : Couple.create(ways.getFirst(), SeamInteraction.rotate(this.cubism$back, ways.getSecond()));
	}

	@ModifyReturnValue(method = "secondary", at = @At("RETURN"))
	private BezierConnection cubism$fromTheOtherEnd(BezierConnection secondary) {
		((EdgeCurve) secondary).cubism$motion(this.cubism$back);
		return secondary;
	}

	@ModifyReturnValue(method = "clone", at = @At("RETURN"))
	private BezierConnection cubism$cloneOverEdge(BezierConnection clone) {
		((EdgeCurve) clone).cubism$motion(this.cubism$motion);
		return clone;
	}

	@ModifyReturnValue(method = "write(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/nbt/CompoundTag;", at = @At("RETURN"))
	private CompoundTag cubism$save(CompoundTag tag) {
		if (this.cubism$motion != null) {
			tag.putIntArray(CUBISM$MOTION, this.cubism$motion);
		}
		return tag;
	}

	@Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;Lnet/minecraft/core/BlockPos;)V", at = @At("TAIL"))
	private void cubism$load(CompoundTag tag, BlockPos localTo, CallbackInfo ci) {
		int[] motion = tag.getIntArray(CUBISM$MOTION);
		if (motion.length == 12) {
			this.cubism$motion(motion);
		}
	}

	/** Create allows no curve this long. So its packets stay as they are, also from a server without Cubism. */
	@Unique
	private boolean cubism$farApart() {
		return Math.abs(this.bePositions.getFirst().getX() - this.bePositions.getSecond().getX()) > 128;
	}

	@Inject(method = "write(Lnet/minecraft/network/FriendlyByteBuf;)V", at = @At("TAIL"))
	private void cubism$send(FriendlyByteBuf buffer, CallbackInfo ci) {
		if (this.cubism$farApart()) {
			buffer.writeVarIntArray(this.cubism$motion == null ? new int[0] : this.cubism$motion);
		}
	}

	@Inject(method = "<init>(Lnet/minecraft/network/FriendlyByteBuf;)V", at = @At("TAIL"))
	private void cubism$receive(FriendlyByteBuf buffer, CallbackInfo ci) {
		int[] motion = this.cubism$farApart() ? buffer.readVarIntArray(12) : new int[0];
		if (motion.length == 12) {
			this.cubism$motion(motion);
		}
	}

	/** Create marks the blocks along a curve for mobs, column by column, and a curve over an edge stands on end. */
	@Inject(method = "rasterise", at = @At("HEAD"), cancellable = true)
	private void cubism$noColumns(CallbackInfoReturnable<Map<?, ?>> cir) {
		if (this.cubism$motion != null) {
			cir.setReturnValue(new HashMap<>());
		}
	}

	@WrapOperation(method = "spawnItems", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
	private boolean cubism$dropWhereStored(Level level, Entity item, Operation<Boolean> original) {
		if (this.cubism$motion != null) {
			item.setPos(EdgeCurve.stored(AcrossEdges.layout(level), this.cubism$motion, item.position()));
		}
		return original.call(level, item);
	}

	@WrapOperation(method = "spawnDestroyParticles", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
	private int cubism$particlesWhereStored(ServerLevel level, ParticleOptions type, double x, double y, double z, int count, double dx, double dy, double dz, double speed, Operation<Integer> original) {
		Vec3 pos = new Vec3(x, y, z);
		if (this.cubism$motion != null) {
			pos = EdgeCurve.stored(AcrossEdges.layout(level), this.cubism$motion, pos);
		}
		return original.call(level, type, pos.x, pos.y, pos.z, count, dx, dy, dz, speed);
	}
}

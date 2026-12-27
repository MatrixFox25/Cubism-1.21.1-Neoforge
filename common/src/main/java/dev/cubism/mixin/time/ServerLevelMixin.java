package dev.cubism.mixin.time;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.time.CubeTime;
import dev.cubism.seam.SeamInteraction;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
	/** An entity reads the darkness of its own face in its goals, such as a zombie that burns or a spider that turns calm. */
	@WrapMethod(method = "tickNonPassenger")
	private void cubism$tickAtLocalTime(Entity entity, Operation<Void> original) {
		CubeTime.at((ServerLevel) (Object) this, entity.getX(), entity.getY(), entity.getZ(), () -> original.call(entity));
	}

	@WrapMethod(method = "tickChunk")
	private void cubism$tickChunkAtLocalTime(LevelChunk chunk, int tickSpeed, Operation<Void> original) {
		CubeTime.at((ServerLevel) (Object) this, chunk.getPos().getMiddleBlockX(), chunk.getMaxBuildHeight() - 1, chunk.getPos().getMiddleBlockZ(), () -> original.call(chunk, tickSpeed));
	}

	// Players see the crack of a block across a seam, so the distance check uses the player moved into the region of the block.
	@WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getX()D"))
	private double cubism$crackViewerX(ServerPlayer player, Operation<Double> original, @Local(argsOnly = true) BlockPos pos) {
		return this.cubism$viewer(player, pos).x;
	}

	@WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getY()D"))
	private double cubism$crackViewerY(ServerPlayer player, Operation<Double> original, @Local(argsOnly = true) BlockPos pos) {
		return this.cubism$viewer(player, pos).y;
	}

	@WrapOperation(method = "destroyBlockProgress", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getZ()D"))
	private double cubism$crackViewerZ(ServerPlayer player, Operation<Double> original, @Local(argsOnly = true) BlockPos pos) {
		return this.cubism$viewer(player, pos).z;
	}

	// Particles and explosions reach players across a seam in the same way.
	@WrapOperation(
		method = "sendParticles(Lnet/minecraft/server/level/ServerPlayer;ZDDDLnet/minecraft/network/protocol/Packet;)Z",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;blockPosition()Lnet/minecraft/core/BlockPos;")
	)
	private BlockPos cubism$particleViewer(
		ServerPlayer player, Operation<BlockPos> original, @Local(argsOnly = true, ordinal = 0) double x, @Local(argsOnly = true, ordinal = 2) double z
	) {
		return BlockPos.containing(this.cubism$viewer(player, x, z));
	}

	@WrapOperation(
		method = "explode(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/damagesource/DamageSource;Lnet/minecraft/world/level/ExplosionDamageCalculator;DDDFZLnet/minecraft/world/level/Level$ExplosionInteraction;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/particles/ParticleOptions;Lnet/minecraft/core/Holder;)Lnet/minecraft/world/level/Explosion;",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(DDD)D")
	)
	private double cubism$explosionViewer(ServerPlayer player, double x, double y, double z, Operation<Double> original) {
		return this.cubism$viewer(player, x, z).distanceToSqr(x, y, z);
	}

	private Vec3 cubism$viewer(ServerPlayer player, BlockPos pos) {
		return this.cubism$viewer(player, pos.getX() + 0.5, pos.getZ() + 0.5);
	}

	private Vec3 cubism$viewer(ServerPlayer player, double x, double z) {
		SeamLayout layout = SeamLayout.of((ServerLevel) (Object) this);
		return layout == null ? player.position() : SeamInteraction.intoRegionOf(layout, player.position(), x, z);
	}
}

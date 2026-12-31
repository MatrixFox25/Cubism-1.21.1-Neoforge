package dev.cubism.compat.servercore.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import me.wesley1808.servercore.common.activation_range.ActivationRange;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * With its activation range on, ServerCore ticks an entity that is far from every player only now and then. It measures
 * in storage, where the next face is far away, so the mobs across an edge stood still in front of the player.
 */
@Mixin(value = ActivationRange.class, remap = false)
public abstract class ActivationRangeMixin {
	@WrapOperation(method = "activateEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
	private static List<Entity> cubism$searchAcrossSeams(ServerLevel level, Entity player, AABB box, Operation<List<Entity>> original) {
		SeamLayout layout = SeamLayout.of(level);
		return layout == null ? original.call(level, player, box)
			: SeamInteraction.acrossSeams(layout, player.getX(), player.getZ(), box, area -> original.call(level, player, area));
	}

	@WrapOperation(method = "isWithinRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getBlockX()I"))
	private static int cubism$xAcrossSeam(ServerPlayer player, Operation<Integer> original, @Local(argsOnly = true) Entity entity) {
		Vec3 shown = cubism$shown(player, entity);
		return shown == null ? original.call(player) : Mth.floor(shown.x);
	}

	@WrapOperation(method = "isWithinRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getBlockY()I"))
	private static int cubism$yAcrossSeam(ServerPlayer player, Operation<Integer> original, @Local(argsOnly = true) Entity entity) {
		Vec3 shown = cubism$shown(player, entity);
		return shown == null ? original.call(player) : Mth.floor(shown.y);
	}

	@WrapOperation(method = "isWithinRange", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;getBlockZ()I"))
	private static int cubism$zAcrossSeam(ServerPlayer player, Operation<Integer> original, @Local(argsOnly = true) Entity entity) {
		Vec3 shown = cubism$shown(player, entity);
		return shown == null ? original.call(player) : Mth.floor(shown.z);
	}

	/** Where the player shows on the face of the entity, or null off the cube. */
	@Unique
	private static Vec3 cubism$shown(ServerPlayer player, Entity entity) {
		SeamLayout layout = SeamLayout.of(player.level());
		return layout == null ? null : SeamInteraction.intoRegionOf(layout, player.position(), entity.getX(), entity.getZ());
	}
}

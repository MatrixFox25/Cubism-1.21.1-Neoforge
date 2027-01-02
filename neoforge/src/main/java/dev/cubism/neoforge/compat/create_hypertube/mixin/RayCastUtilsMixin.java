package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.utils.RayCastUtils;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The way that a player looks, as the face of the block has it. */
@Mixin(value = RayCastUtils.class, remap = false)
public abstract class RayCastUtilsMixin {
	@WrapOperation(method = "getDirectionFromHitResult(Lnet/minecraft/world/entity/player/Player;Ljava/util/function/Supplier;Z)Lnet/minecraft/core/Direction;", at = @At(value = "INVOKE", ordinal = 1, target = "Lcom/pedrorok/hypertube/utils/RayCastUtils;getFromPlayer(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/core/Direction;"))
	private static Direction cubism$onFaceOfBlock(Player player, Operation<Direction> original, @Local(ordinal = 0) HitResult hit) {
		return AcrossEdges.turn(player.level(), player.blockPosition(), ((BlockHitResult) hit).getBlockPos(), original.call(player));
	}
}

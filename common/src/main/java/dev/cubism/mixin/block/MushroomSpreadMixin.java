package dev.cubism.mixin.block;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.MushroomBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** As {@link RandomSpreadMixin}, for mushrooms. Their first two offsets span the box that they count, not a target. */
@Mixin(MushroomBlock.class)
public abstract class MushroomSpreadMixin {
	@ModifyExpressionValue(method = "randomTick", require = 2, at = {
		@At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(III)Lnet/minecraft/core/BlockPos;", ordinal = 2),
		@At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(III)Lnet/minecraft/core/BlockPos;", ordinal = 3)
	})
	private BlockPos cubism$spreadAcross(BlockPos target, @Local(argsOnly = true) ServerLevel level) {
		return SeamContact.real(level, target);
	}
}

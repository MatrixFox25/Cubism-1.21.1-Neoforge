package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.sable.AcrossSeams;
import dev.cubism.compat.sable.ShipTerrain;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LevelAccelerator.class, remap = false)
public abstract class LevelAcceleratorMixin implements AcrossSeams {
	@Unique private @Nullable ServerLevel cubism$level;

	@Override
	public void cubism$readAcrossSeams(ServerLevel level) {
		this.cubism$level = level;
	}

	@ModifyReturnValue(
		method = "getBlockState(Lnet/minecraft/world/level/chunk/LevelChunk;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;",
		at = @At("RETURN")
	)
	private BlockState cubism$blockAcrossSeam(BlockState state, @Local(argsOnly = true) BlockPos pos) {
		BlockState across = this.cubism$level == null || !state.isAir() ? null : ShipTerrain.blockAcross(this.cubism$level, pos);
		return across == null ? state : across;
	}
}

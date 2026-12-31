package dev.cubism.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.sable.ShipTerrain;
import dev.ryanhcode.sable.api.SubLevelAssemblyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sable writes the blocks of a ship that turns back into blocks straight into the chunks. Past the wedge of a face nobody
 * sees them, and they would be lost, so they go to the face that owns the place.
 */
@Mixin(value = SubLevelAssemblyHelper.class, remap = false)
public abstract class SubLevelAssemblyHelperMixin {
	@WrapOperation(
		method = "moveBlocks",
		at = @At(
			value = "INVOKE", ordinal = 0,
			target = "Lnet/minecraft/world/level/chunk/LevelChunk;setBlockState(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;"
		)
	)
	private static @Nullable BlockState cubism$placeAcrossSeam(
		LevelChunk chunk, BlockPos pos, BlockState state, boolean moved, Operation<BlockState> original, @Local(ordinal = 0) @Nullable CompoundTag blockEntity
	) {
		if (chunk.getLevel() instanceof ServerLevel level) {
			BlockPos owner = ShipTerrain.ownerAcross(level, pos);
			if (owner != null) {
				ShipTerrain.place(level, pos, owner, state, blockEntity);
				return null;
			}
		}
		return original.call(chunk, pos, state, moved);
	}

	@WrapOperation(
		method = "moveBlocks",
		at = @At(
			value = "INVOKE", ordinal = 1,
			target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"
		)
	)
	private static @Nullable BlockEntity cubism$blockEntityAcrossSeam(ServerLevel level, BlockPos pos, Operation<BlockEntity> original) {
		BlockPos owner = ShipTerrain.ownerAcross(level, pos);
		return original.call(level, owner == null ? pos : owner);
	}
}

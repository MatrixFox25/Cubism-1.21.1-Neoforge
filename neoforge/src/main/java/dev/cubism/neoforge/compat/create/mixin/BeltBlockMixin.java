package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeltBlock.class)
public abstract class BeltBlockMixin {
	@WrapOperation(method = "initBelt", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlock;nextSegmentPosition(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$startOverEdge(BlockState state, BlockPos pos, boolean forward, Operation<BlockPos> original, Level level) {
		return cubism$next(level, state, pos, forward, original);
	}

	@WrapOperation(method = "getBeltChain", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlock;nextSegmentPosition(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$chainOverEdge(BlockState state, BlockPos pos, boolean forward, Operation<BlockPos> original, LevelAccessor level) {
		return cubism$next(level, state, pos, forward, original);
	}

	@WrapOperation(method = "onRemove", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltBlock;nextSegmentPosition(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Z)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$breakOverEdge(BlockState state, BlockPos pos, boolean forward, Operation<BlockPos> original, BlockState removed, Level level) {
		return cubism$next(level, state, pos, forward, original);
	}

	@Unique
	private static BlockPos cubism$next(BlockGetter level, BlockState state, BlockPos pos, boolean forward, Operation<BlockPos> original) {
		BlockPos next = original.call(state, pos, forward);
		if (next == null || !EdgeBelt.flat(state)) {
			return next;
		}
		Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
		return EdgeBelt.next(level, pos, forward ? facing : facing.getOpposite()).pos();
	}

	@ModifyReturnValue(method = {"getShape", "getCollisionShape"}, at = @At("RETURN"))
	private VoxelShape cubism$bentShape(VoxelShape shape, BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		VoxelShape bent = EdgeBelt.shape(level, pos, state);
		return bent == null ? shape : bent;
	}
}

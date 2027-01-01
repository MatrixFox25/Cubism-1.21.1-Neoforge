package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltSlicer;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Belts get longer and shorter, join and split at an edge as elsewhere. */
@Mixin(BeltSlicer.class)
public abstract class BeltSlicerMixin {
	@WrapOperation(method = {"useWrench", "useConnector"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$forwardOverEdge(BlockPos pos, Vec3i vector, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return cubism$along(level, pos, true, original.call(pos, vector));
	}

	@WrapOperation(method = {"useWrench", "useConnector"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;subtract(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$backOverEdge(BlockPos pos, Vec3i vector, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return cubism$along(level, pos, false, original.call(pos, vector));
	}

	@Unique
	private static BlockPos cubism$along(Level level, BlockPos pos, boolean forward, BlockPos next) {
		BlockState belt = level.getBlockState(pos);
		return EdgeBelt.flat(belt) ? EdgeBelt.next(level, pos, forward ? belt.getValue(BeltBlock.HORIZONTAL_FACING) : belt.getValue(BeltBlock.HORIZONTAL_FACING).getOpposite()).pos() : next;
	}

	/** The facing of the other belt goes against that of this one. */
	@WrapOperation(method = "useConnector", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private static BlockState cubism$otherBelt(Level level, BlockPos next, Operation<BlockState> original, @Local(argsOnly = true) BlockPos pos) {
		return EdgeBelt.turned(level, next, original.call(level, next), pos);
	}

	@WrapOperation(method = "useConnector", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;switchToBlockState(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)V"))
	private static void cubism$joinOverEdge(Level level, BlockPos to, BlockState state, Operation<Void> original, @Local(argsOnly = true) BlockPos pos) {
		original.call(level, to, EdgeBelt.turned(level, pos, state, to));
	}

	/** The segments get the state of the one that the player clicked. */
	@WrapOperation(method = {"useWrench", "useConnector"}, at = @At(value = "INVOKE", target = "Lcom/simibubi/create/foundation/block/ProperWaterloggedBlock;withWater(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private static BlockState cubism$turnedState(LevelAccessor accessor, BlockState state, BlockPos to, Operation<BlockState> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		return original.call(accessor, EdgeBelt.turned(level, pos, state, to), to);
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** These ask the inventory beside them by the place it is stored at, so the side turns into its frame. */
@Mixin({BasinBlockEntity.class, FrogportBlockEntity.class})
public abstract class MachineSideMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getCapability(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;)Ljava/lang/Object;"))
	private Object cubism$sideAcrossEdge(Level level, BlockCapability<?, ?> capability, BlockPos pos, Object side, Operation<Object> original) {
		return original.call(level, capability, pos, side instanceof Direction direction ? AcrossEdges.turn(level, ((BlockEntity) (Object) this).getBlockPos(), pos, direction) : side);
	}
}

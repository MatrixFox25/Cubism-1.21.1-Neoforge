package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.FlowSource;
import com.simibubi.create.content.logistics.itemHatch.ItemHatchBlock;
import com.simibubi.create.content.logistics.packagePort.frogport.FrogportBlockEntity;
import com.simibubi.create.content.logistics.packager.AllInventoryIdentifiers;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.redstone.smartObserver.SmartObserverBlock;
import com.simibubi.create.content.redstone.smartObserver.SmartObserverBlockEntity;
import com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.inventory.CapManipulationBehaviourBase;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** These read the block entity beside them only to find out what is there, and take its place from it or use none. */
@Mixin({
	CapManipulationBehaviourBase.class, FlowSource.FluidHandler.class, BasinBlockEntity.class, PackagerBlockEntity.class, AllInventoryIdentifiers.class,
	FrogportBlockEntity.class, ThresholdSwitchBlockEntity.class, SmartObserverBlock.class, SmartObserverBlockEntity.class, ItemHatchBlock.class
})
public abstract class NeighborMachineMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private static BlockEntity cubism$acrossEdge(Level level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}
}

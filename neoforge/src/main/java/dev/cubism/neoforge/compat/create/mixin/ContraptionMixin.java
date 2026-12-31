package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.MountedStorageManager;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamStates;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A contraption that stops over an edge puts its blocks on the face that owns the place. Create set them past the wedge,
 * where a block that cannot turn went nowhere and every other lost what was in it.
 */
@Mixin(Contraption.class)
public abstract class ContraptionMixin {
	@Shadow
	protected MountedStorageManager storage;

	@WrapOperation(method = "addBlocksToWorld", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/contraptions/Contraption;customBlockPlacement(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;)Z"))
	private boolean cubism$placeAcrossEdge(Contraption contraption, LevelAccessor accessor, BlockPos pos, BlockState state, Operation<Boolean> original, @Local StructureBlockInfo block) {
		if (original.call(contraption, accessor, pos, state)) {
			return true;
		}
		BlockPos owner = accessor instanceof ServerLevel ? AcrossEdges.owner(accessor, pos) : null;
		if (owner == null) {
			return false;
		}
		Level level = (Level) accessor;
		SeamLayout layout = AcrossEdges.layout(level);
		BlockState turned = SeamStates.turn(layout, state, layout.faceIndexAt(pos.getX()), layout.faceIndexAt(owner.getX()));
		if (turned.isAir() || level.getBlockState(owner).getDestroySpeed(level, owner) == -1.0F) {
			if (!state.isAir()) {
				Block.dropResources(state, level, owner, null);
				MountedItemStorage items = this.storage.getAllItemStorages().get(block.pos());
				if (items != null) {
					for (int slot = 0; slot < items.getSlots(); slot++) {
						Block.popResource(level, owner, items.getStackInSlot(slot));
					}
				}
			}
			return true;
		}
		level.destroyBlock(owner, true);
		level.setBlock(owner, turned, Block.UPDATE_MOVE_BY_PISTON | Block.UPDATE_ALL);
		BlockEntity blockEntity = level.getBlockEntity(owner);
		if (blockEntity != null && block.nbt() != null) {
			CompoundTag tag = block.nbt().copy();
			tag.putInt("x", owner.getX());
			tag.putInt("y", owner.getY());
			tag.putInt("z", owner.getZ());
			blockEntity.loadWithComponents(tag, level.registryAccess());
		}
		this.storage.unmount(level, block, owner, blockEntity);
		return true;
	}
}

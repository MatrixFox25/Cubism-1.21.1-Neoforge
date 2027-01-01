package dev.cubism.neoforge.transfermixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.seam.SeamContact;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.BlockCapability;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Pipes, funnels and other machines of mods reach an inventory or a tank through a capability of the block next to them.
 * Past the wedge there is only cleared air, so the block of the face that owns the position answers, with the side turned.
 */
@Mixin(BlockCapability.class)
public abstract class BlockCapabilityMixin {
	@WrapMethod(method = "getCapability")
	private Object cubism$acrossSeam(Level level, BlockPos pos, @Nullable BlockState state, @Nullable BlockEntity blockEntity, Object context, Operation<Object> original) {
		// Only levels of the server: the level of a contraption or of a scene in a guide book has the dimension of the
		// world around it, but places of its own.
		BlockPos owner = level instanceof ServerLevel && blockEntity == null ? SeamContact.loadedOwner(level, pos) : null;
		return owner == null ? original.call(level, pos, state, blockEntity, context)
			: original.call(level, owner, null, null, context instanceof Direction side ? SeamContact.turned(level, pos, owner, side) : context);
	}
}

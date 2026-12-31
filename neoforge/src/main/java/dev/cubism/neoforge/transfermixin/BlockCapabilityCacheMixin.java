package dev.cubism.neoforge.transfermixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamContact;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import org.spongepowered.asm.mixin.Mixin;

import java.util.function.BooleanSupplier;

/**
 * A cache listens for changes at its position. Past the wedge nothing ever changes, so the cache is for the owner
 * position. It does not need the chunk of the owner yet, as it asks again when that chunk loads.
 */
@Mixin(BlockCapabilityCache.class)
public abstract class BlockCapabilityCacheMixin {
	@WrapMethod(method = "create(Lnet/neoforged/neoforge/capabilities/BlockCapability;Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Ljava/lang/Object;Ljava/util/function/BooleanSupplier;Ljava/lang/Runnable;)Lnet/neoforged/neoforge/capabilities/BlockCapabilityCache;")
	private static BlockCapabilityCache<?, ?> cubism$acrossSeam(BlockCapability<?, ?> capability, ServerLevel level, BlockPos pos, Object context,
			BooleanSupplier isValid, Runnable invalidated, Operation<BlockCapabilityCache<?, ?>> original) {
		SeamLayout layout = SeamLayout.of(level);
		BlockPos owner = layout == null ? pos : SeamInteraction.owner(layout, pos);
		return original.call(capability, level, owner,
			owner != pos && context instanceof Direction side ? SeamContact.turned(level, pos, owner, side) : context, isValid, invalidated);
	}
}

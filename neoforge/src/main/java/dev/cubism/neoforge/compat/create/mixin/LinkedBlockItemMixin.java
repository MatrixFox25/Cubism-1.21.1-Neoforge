package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.redstone.displayLink.ClickToLinkBlockItem;
import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Display links, stations, signals and train observers are placed for a block that was clicked before. They keep the
 * difference of the two places in storage, which finds the block on any face, so only the range needs the edge.
 */
@Mixin({ClickToLinkBlockItem.class, TrackTargetingBlockItem.class})
public abstract class LinkedBlockItemMixin {
	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private boolean cubism$closeOverEdge(BlockPos selected, Vec3i placed, double distance, Operation<Boolean> original, UseOnContext context) {
		return original.call(AcrossEdges.shown(context.getLevel(), selected, new BlockPos(placed)), placed, distance);
	}

	/** The block beside the clicked one can belong to the next face. */
	@ModifyExpressionValue(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;I)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$placedOverEdge(BlockPos placed, UseOnContext context) {
		return AcrossEdges.real(context.getLevel(), placed);
	}
}

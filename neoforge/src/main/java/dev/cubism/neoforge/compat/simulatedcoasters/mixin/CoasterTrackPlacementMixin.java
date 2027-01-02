package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.silvergold.simulatedcoasters.track.CoasterTrackPlacement;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A new track is worked out on the face of its first anchor. */
@Mixin(value = CoasterTrackPlacement.class, remap = false)
public abstract class CoasterTrackPlacementMixin {
	@Shadow
	public static BlockPos readAnchorFirstSelection(ItemStack stack) {
		throw new AssertionError();
	}

	@WrapMethod(method = "tryConnect")
	private static CoasterTrackPlacement.PlacementInfo cubism$onOneFace(
		Level level, Player player, BlockPos second, BlockState state, ItemStack stack, boolean girder, boolean maximise, boolean cache,
		Operation<CoasterTrackPlacement.PlacementInfo> original
	) {
		BlockPos first = readAnchorFirstSelection(stack);
		BlockPos shown = first == null ? second : AcrossEdges.shown(level, second, first);
		BlockState turned = EdgeCoasters.state(level, shown, state);
		return original.call(level, player, shown, turned, stack, girder, maximise, cache);
	}

	@ModifyVariable(method = "commitSecondAnchorOnServer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static BlockPos cubism$committedOnThisFace(BlockPos second, @Local(argsOnly = true) ServerPlayer player, @Local(argsOnly = true, ordinal = 0) BlockPos first) {
		return first == null ? second : AcrossEdges.shown(player.level(), second, first);
	}

	@ModifyVariable(method = {"anchorConnectionAcrossSubLevels", "anchorConnectionExceedsMaxSpan"}, at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private static BlockPos cubism$measuredOnThisFace(BlockPos second, @Local(argsOnly = true) Level level, @Local(argsOnly = true, ordinal = 0) BlockPos first) {
		return AcrossEdges.shown(level, second, first);
	}
}

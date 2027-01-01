package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.spongepowered.asm.mixin.Mixin;

/** Power Grid hears of a click through Architectury, which passes on the block and the side but not the place on it. */
@Mixin(CommonHooks.class)
public abstract class CommonHooksMixin {
	@WrapMethod(method = "onRightClickBlock")
	private static PlayerInteractEvent.RightClickBlock cubism$keepClick(Player player, InteractionHand hand, BlockPos pos, BlockHitResult hit,
		Operation<PlayerInteractEvent.RightClickBlock> original) {
		return EdgeWires.whileClicked(hit, () -> original.call(player, hand, pos, hit));
	}
}

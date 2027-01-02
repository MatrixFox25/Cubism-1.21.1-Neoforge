package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.HitResult;
import org.patryk3211.powergrid.electricity.wire.WireItem;
import org.patryk3211.powergrid.electricity.wire.powercord.CordItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A wire looks again for what the player clicks, and did nothing when that was not the clicked block itself. */
@Mixin({WireItem.class, CordItem.class})
public abstract class WirePickMixin {
	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;pick(DFZ)Lnet/minecraft/world/phys/HitResult;"))
	private static HitResult cubism$clickedBlock(Player player, double reach, float partialTicks, boolean fluids, Operation<HitResult> original) {
		return EdgeWires.clicked(player.level(), original.call(player, reach, partialTicks, fluids));
	}
}

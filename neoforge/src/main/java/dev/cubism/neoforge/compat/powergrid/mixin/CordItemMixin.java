package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.powercord.CordItem;
import org.patryk3211.powergrid.electricity.wire.powercord.ICordEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CordItem.class)
public abstract class CordItemMixin {
	@WrapMethod(method = "connect(Lorg/patryk3211/powergrid/electricity/wire/powercord/ICordEndpoint;Lorg/patryk3211/powergrid/electricity/wire/powercord/ICordEndpoint;Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;")
	private static InteractionResult cubism$startInWedge(ICordEndpoint first, ICordEndpoint second, UseOnContext context, Operation<InteractionResult> original) {
		Level level = context.getLevel();
		return first.isValid(level) && second.isValid(level) && EdgeWires.startsAtSecond(level, first.getExactPosition(level), second.getExactPosition(level))
			? original.call(second, first, context)
			: original.call(first, second, context);
	}

	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$strandsAcrossEdge(Vec3 first, Vec3 second, Operation<Double> original, @Local(argsOnly = true) Player player) {
		return original.call(first, AcrossEdges.shown(player.level(), second, first));
	}
}

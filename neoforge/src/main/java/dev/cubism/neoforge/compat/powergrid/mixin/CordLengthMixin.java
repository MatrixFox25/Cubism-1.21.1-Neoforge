package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.light.string.StringLightCordEntity;
import org.patryk3211.powergrid.electricity.wire.powercord.CordEntity;
import org.patryk3211.powergrid.electricity.wire.powercord.ICordEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin({CordEntity.class, StringLightCordEntity.class})
public abstract class CordLengthMixin {
	@WrapOperation(method = "create", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/powercord/ICordEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$lengthAcrossEdge(ICordEndpoint second, Level level, Operation<Vec3> original, @Local(argsOnly = true, ordinal = 0) ICordEndpoint first) {
		return AcrossEdges.shown(level, original.call(second, level), first.getExactPosition(level));
	}
}

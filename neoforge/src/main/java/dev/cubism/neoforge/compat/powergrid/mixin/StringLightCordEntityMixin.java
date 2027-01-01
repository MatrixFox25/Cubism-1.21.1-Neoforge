package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.light.string.StringLightCordEntity;
import org.patryk3211.powergrid.electricity.wire.IWireEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The light of a string of lights is blocks along the line between its ends. */
@Mixin(StringLightCordEntity.class)
public abstract class StringLightCordEntityMixin {
	@WrapOperation(method = "setLightBlocks", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/IWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$lightAcrossEdge(IWireEndpoint second, Level level, Operation<Vec3> original, @Local(ordinal = 0) Vec3 first) {
		return AcrossEdges.shown(level, original.call(second, level), first);
	}
}

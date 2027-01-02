package dev.cubism.neoforge.compat.createaddition.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mrh0.createaddition.compat.sable.SableUtil;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** With Sable the mod measures its wires here, and breaks those that got too long. */
@Mixin(SableUtil.class)
public abstract class SableUtilMixin {
	@WrapOperation(method = "localNodeDistSq", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/SableCompanion;distanceSquaredWithSubLevels(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Position;Lnet/minecraft/core/Position;)D"))
	private static double cubism$lengthAcrossEdge(SableCompanion sable, Level level, Position first, Position second, Operation<Double> original) {
		return original.call(sable, level, first, AcrossEdges.shown(level, (Vec3) second, (Vec3) first));
	}

	@WrapOperation(method = "nodeWireOffsetRelativeTo", at = @At(value = "INVOKE", target = "Lcom/mrh0/createaddition/compat/sable/SableUtil;transformRelativeTo(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/Vec3;F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$endAcrossEdge(Level level, BlockPos pos, Vec3 end, float partialTick, Operation<Vec3> original) {
		return AcrossEdges.shown(level, original.call(level, pos, end, partialTick), Vec3.atCenterOf(pos));
	}
}

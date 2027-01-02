package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(HangingWireEntity.class)
public abstract class HangingWireEntityMixin {
	@WrapMethod(method = "create")
	private static HangingWireEntity cubism$startInWedge(Level level, BlockWireEndpoint first, BlockWireEndpoint second, ItemStack item, @Nullable Float resistance,
		Operation<HangingWireEntity> original) {
		return EdgeWires.startsAtSecond(level, first.getExactPosition(level), second.getExactPosition(level))
			? original.call(level, second, first, item, resistance)
			: original.call(level, first, second, item, resistance);
	}

	@WrapOperation(method = "create", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$lengthAcrossEdge(BlockWireEndpoint second, Level level, Operation<Vec3> original, @Local(argsOnly = true, ordinal = 0) BlockWireEndpoint first) {
		return AcrossEdges.shown(level, original.call(second, level), first.getExactPosition(level));
	}
}

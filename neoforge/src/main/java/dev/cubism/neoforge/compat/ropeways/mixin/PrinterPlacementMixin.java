package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.block.entity.RopeLinkBehaviour;
import net.liukrast.ropeways.world.level.ropeway.PrinterPlacement;
import net.liukrast.ropeways.world.level.ropeway.RopeCircuit;
import net.liukrast.ropeways.world.level.ropeway.RopeGeometry;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** A printer or an observer looks for a rope on its own face. */
@Mixin(value = PrinterPlacement.class, remap = false)
public abstract class PrinterPlacementMixin {
	@WrapOperation(method = {"span", "station"}, at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeChains;wrap(Lnet/minecraft/world/level/BlockGetter;Lnet/liukrast/ropeways/world/level/block/entity/RopeLinkBehaviour;)Lnet/liukrast/ropeways/world/level/ropeway/RopeGeometry$Wrap;"))
	private static RopeGeometry.Wrap cubism$ropeOnFace(BlockGetter level, RopeLinkBehaviour link, Operation<RopeGeometry.Wrap> original, @Local(argsOnly = true) BlockPos pos) {
		return EdgeRopes.turned(level, original.call(level, link), link.getPos(), pos);
	}

	@WrapOperation(method = "station", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopeCircuit;nodes()Ljava/util/List;"))
	private static List<RopeNode> cubism$wheelsOnFace(RopeCircuit circuit, Operation<List<RopeNode>> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
		return EdgeRopes.near(level, circuit, Vec3.atCenterOf(pos));
	}
}

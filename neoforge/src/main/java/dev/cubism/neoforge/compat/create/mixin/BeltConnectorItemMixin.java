package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Two shafts on two faces take a belt that turns over the edge between them. */
@Mixin(BeltConnectorItem.class)
public abstract class BeltConnectorItemMixin {
	/** A first shaft that is far off in storage can be close over the edge. */
	@WrapOperation(method = "useOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private boolean cubism$closeOverEdge(BlockPos first, Vec3i second, double distance, Operation<Boolean> original, UseOnContext context) {
		return original.call(AcrossEdges.shown(context.getLevel(), first, new BlockPos(second)), second, distance);
	}

	@WrapMethod(method = "canConnect")
	private static boolean cubism$canConnectOverEdge(Level level, BlockPos first, BlockPos second, Operation<Boolean> original) {
		return AcrossEdges.motion(level, first, second) == null ? original.call(level, first, second) : EdgeBelt.between(level, first, second) != null;
	}

	@WrapMethod(method = "createBelts")
	private static void cubism$createOverEdge(Level level, BlockPos start, BlockPos end, Operation<Void> original) {
		List<EdgeBelt.Step> cells = AcrossEdges.motion(level, start, end) == null ? null : EdgeBelt.between(level, start, end);
		if (cells == null) {
			original.call(level, start, end);
		} else {
			EdgeBelt.create(level, cells);
		}
	}
}

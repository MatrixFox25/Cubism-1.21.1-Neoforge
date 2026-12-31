package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.trains.entity.CarriageEntityHandler;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;

/** A carriage that hangs over an edge is past the wedge. It is there as long as the ground of the next face is. */
@Mixin(CarriageEntityHandler.class)
public abstract class CarriageEntityHandlerMixin {
	@WrapMethod(method = "isActiveChunk")
	private static boolean cubism$groundAcrossEdge(Level level, BlockPos pos, Operation<Boolean> original) {
		SeamLayout layout = AcrossEdges.layout(level);
		return original.call(level, layout == null ? pos : SeamInteraction.owner(layout, pos));
	}
}

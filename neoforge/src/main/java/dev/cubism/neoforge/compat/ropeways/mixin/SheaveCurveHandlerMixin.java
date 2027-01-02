package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.liukrast.ropeways.world.level.ropeway.SheaveCurve;
import net.liukrast.ropeways.world.level.ropeway.SheaveCurveHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;

import java.util.List;

/** A curve of sheaves lies flat, so it cannot go over an edge. The player is told that it is too steep, and not that it is too long. */
@Mixin(value = SheaveCurveHandler.class, remap = false)
public abstract class SheaveCurveHandlerMixin {
	@WrapMethod(method = "attempt")
	private static SheaveCurveHandler.Attempt cubism$notOverEdge(BlockGetter level, BlockPos from, BlockPos to, BlockState toState, Operation<SheaveCurveHandler.Attempt> original) {
		SheaveCurveHandler.Attempt attempt = original.call(level, from, to, toState);
		if (AcrossEdges.motion(level, to, from) == null) {
			return attempt;
		}
		Vec3 start = attempt.path().getFirst();
		boolean far = attempt.message() == null || attempt.message().equals(SheaveCurve.Problem.TOO_LONG.key);
		return new SheaveCurveHandler.Attempt(null, far ? SheaveCurve.Problem.TOO_STEEP.key : attempt.message(),
			List.of(start, AcrossEdges.shown(level, attempt.path().getLast(), start)), attempt.placing());
	}
}

package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.patryk3211.powergrid.electricity.base.ITerminalPlacement;
import org.patryk3211.powergrid.utility.BlockTrace;
import org.spongepowered.asm.mixin.Mixin;

/** A wire looks for its way around the real block across an edge, which also lets it into the terminal that it goes to. */
@Mixin(BlockTrace.class)
public abstract class BlockTraceMixin {
	@WrapMethod(method = "lambda$raycast$0")
	private static BlockHitResult cubism$hitAcrossEdge(Level level, Vec3 start, Vec3 end, @Nullable ITerminalPlacement through, Object context, BlockPos pos, Operation<BlockHitResult> original) {
		BlockPos owner = AcrossEdges.owner(level, pos);
		int[] there = owner == null ? null : AcrossEdges.motion(level, pos, owner);
		if (there == null) {
			return original.call(level, start, end, through, context, pos);
		}
		BlockHitResult hit = original.call(level, SeamInteraction.move(there, start), SeamInteraction.move(there, end), through, context, owner);
		if (hit == null) {
			return null;
		}
		int[] back = AcrossEdges.motion(level, owner, pos);
		return new BlockHitResult(SeamInteraction.move(back, hit.getLocation()), SeamInteraction.rotate(back, hit.getDirection()), pos.immutable(), hit.isInside());
	}
}

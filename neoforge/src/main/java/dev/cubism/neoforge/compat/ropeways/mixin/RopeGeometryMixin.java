package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.ropeway.RopeGeometry;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import org.spongepowered.asm.mixin.Mixin;

import java.util.Arrays;
import java.util.List;

/** What lies on top of a wheel, and which wheels are beside each other, is told on the face of the wheel. */
@Mixin(value = RopeGeometry.class, remap = false)
public abstract class RopeGeometryMixin {
	@WrapMethod(method = "windings")
	private static int[] cubism$windingsOnOwnFace(List<RopeNode> nodes, boolean closed, Operation<int[]> original) {
		int[] windings = original.call(nodes, closed);
		boolean[] done = new boolean[nodes.size()];
		for (int i = 0; i < done.length; i++) {
			int[] turn = done[i] ? null : EdgeRopes.turn(nodes.get(i));
			if (turn == null) {
				continue;
			}
			int[] own = original.call(EdgeRopes.move(EdgeRopes.back(turn), nodes), closed);
			for (int j = i; j < done.length; j++) {
				if (Arrays.equals(turn, EdgeRopes.turn(nodes.get(j)))) {
					windings[j] = own[j];
					done[j] = true;
				}
			}
		}
		return windings;
	}

	@WrapMethod(method = "sameTrain")
	private static boolean cubism$trainOnOwnFace(RopeNode a, RopeNode b, Operation<Boolean> original) {
		int[] turn = EdgeRopes.turn(a);
		if (!Arrays.equals(turn, EdgeRopes.turn(b))) {
			return false;
		}
		if (turn != null) {
			List<RopeNode> own = EdgeRopes.move(EdgeRopes.back(turn), List.of(a, b));
			return original.call(own.getFirst(), own.getLast());
		}
		return original.call(a, b);
	}
}

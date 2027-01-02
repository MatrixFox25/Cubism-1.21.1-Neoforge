package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.mrjulsen.paw.util.collision.ICollisionProvider;
import de.mrjulsen.paw.util.collision.RaycastHitResult;
import de.mrjulsen.paw.util.collision.RaycastUtils;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import dev.cubism.seam.SeamInteraction;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player points at a wire or at a cantilever of the next face, where the ray goes on in the frame of that face. */
@Mixin(value = RaycastUtils.class, remap = false)
public abstract class RaycastUtilsMixin {
	@WrapOperation(method = "rayTrace", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;"))
	private static BlockHitResult cubism$clipOverEdge(Level level, ClipContext context, Operation<BlockHitResult> original) {
		SeamLayout layout = AcrossEdges.layout(level);
		return layout == null ? original.call(level, context) : SeamInteraction.clip(level, layout, context);
	}

	@WrapOperation(method = "rayTrace", at = @At(value = "INVOKE", target = "Lde/mrjulsen/paw/util/collision/ICollisionProvider;tryHit(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lorg/joml/Vector3d;Lorg/joml/Vector3d;)Ljava/util/Optional;"))
	private static Optional<RaycastHitResult> cubism$hitOnNextFace(
		ICollisionProvider provider, Level level, BlockPos pos, Vector3d start, Vector3d way, Operation<Optional<RaycastHitResult>> original
	) {
		BlockPos stored = AcrossEdges.stored(level, pos);
		int[] there = AcrossEdges.motion(level, pos, stored);
		if (there == null) {
			return original.call(provider, level, pos, start, way);
		}
		int[] back = AcrossEdges.motion(level, stored, pos);
		return original.call(provider, level, stored, EdgeWires.move(there, start), EdgeWires.rotate(there, way))
			.map(hit -> new RaycastHitResult(SeamInteraction.move(back, hit.getLocation()), hit.getBlockPos(), hit.getDistance(), hit.getHitData()));
	}
}

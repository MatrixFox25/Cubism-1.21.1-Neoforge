package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import de.mrjulsen.wires.WirePoints;
import de.mrjulsen.wires.graph.IWireGraph;
import de.mrjulsen.wires.graph.NewWireCollision;
import de.mrjulsen.wires.graph.NewWireCollision.WireBlockCollision;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import java.util.Collection;
import java.util.Map;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The points of a wire are in the frame of its first end, and its blocks are where they are stored. */
@Mixin(value = NewWireCollision.class, remap = false)
public abstract class NewWireCollisionMixin {
	@Shadow @Final private IWireGraph graph;

	@Shadow
	public abstract WirePoints getWirePointsOf(String name);

	@ModifyReturnValue(method = "traceAlongWire", at = @At("RETURN"))
	private Map<BlockPos, WireBlockCollision> cubism$onEachFace(Map<BlockPos, WireBlockCollision> pieces) {
		return EdgeWires.onEachFace(this.graph.getLevel(), (NewWireCollision) (Object) this, pieces);
	}

	@WrapMethod(method = "collisionsInBlock")
	private Collection<WireBlockCollision> cubism$pastTheEdge(BlockPos pos, Operation<Collection<WireBlockCollision>> original) {
		return EdgeWires.inBlock(this.graph.getLevel(), (NewWireCollision) (Object) this, pos, original::call);
	}

	@ModifyVariable(method = "worldPosToWirePos", at = @At("HEAD"), argsOnly = true)
	private Vector3d cubism$inFrameOfWire(Vector3d pos, @Local(argsOnly = true) String name) {
		return EdgeWires.shown(this.graph.getLevel(), pos, this.getWirePointsOf(name).vertices()[0]);
	}

	@ModifyReturnValue(method = "wirePosToWorldPos", at = @At("RETURN"))
	private Vector3d cubism$onItsFace(Vector3d pos) {
		return EdgeWires.stored(this.graph.getLevel(), pos);
	}
}

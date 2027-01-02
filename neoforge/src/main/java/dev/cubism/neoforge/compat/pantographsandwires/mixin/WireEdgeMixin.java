package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.mrjulsen.wires.graph.IWireGraph;
import de.mrjulsen.wires.graph.WireEdge;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** What a wire costs, and what it gives back. */
@Mixin(value = WireEdge.class, remap = false)
public abstract class WireEdgeMixin {
	@Shadow @Final private IWireGraph graph;

	@WrapOperation(method = "length", at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;distance(Lorg/joml/Vector3dc;)D"))
	private double cubism$lengthOverEdge(Vector3d from, Vector3dc to, Operation<Double> original) {
		return EdgeWires.distance(this.graph.getLevel(), from, new Vector3d(to));
	}
}

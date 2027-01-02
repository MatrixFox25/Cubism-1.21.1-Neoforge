package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.mrjulsen.paw.item.CatenaryWireType;
import de.mrjulsen.wires.graph.data.WireConnectionData;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The upper wire of a catenary sags as far as there is room over the lower one. */
@Mixin(value = CatenaryWireType.class, remap = false)
public abstract class CatenaryWireTypeMixin {
	@WrapOperation(method = "buildWire", at = @At(value = "INVOKE", target = "Ljava/lang/Math;min(DD)D", ordinal = 0))
	private double cubism$roomOnItsFace(double first, double second, Operation<Double> original, @Local(argsOnly = true) WireConnectionData data) {
		return original.call(first, data.connectorB() instanceof EdgeWires.TurnedCantilever turned ? turned.room : second);
	}
}

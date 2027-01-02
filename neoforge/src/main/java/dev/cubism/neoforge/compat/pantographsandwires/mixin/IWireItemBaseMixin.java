package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import de.mrjulsen.wires.item.IWireItemBase;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import net.minecraft.world.entity.player.Player;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The limit of a wire, for the point that is clicked and for the text over the hotbar. */
@Mixin(value = IWireItemBase.class, remap = false)
public interface IWireItemBaseMixin {
	@WrapOperation(method = {"testPoint", "createHudInfoText"}, at = @At(value = "INVOKE", target = "Lorg/joml/Vector3d;distance(Lorg/joml/Vector3dc;)D"))
	private double cubism$distanceOverEdge(Vector3d from, Vector3dc to, Operation<Double> original, @Local(argsOnly = true) Player player) {
		return EdgeWires.distance(player.level(), from, new Vector3d(to));
	}
}

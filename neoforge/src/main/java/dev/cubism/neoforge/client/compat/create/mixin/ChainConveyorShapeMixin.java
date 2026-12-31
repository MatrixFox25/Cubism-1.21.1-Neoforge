package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorShape;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChainConveyorShape.ChainConveyorOBB.class)
public abstract class ChainConveyorShapeMixin {
	@Shadow
	AABB bounds;

	/** The places on a chain count from the distance of the conveyors. In storage that is no distance over an edge, but the chain is as long as it shows. */
	@ModifyExpressionValue(method = "getChainPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;length()D"))
	private double cubism$lengthOverEdge(double length) {
		// Both ends of a chain are on the rim, 35 degrees off the straight line between the wheels.
		double shown = this.bounds.getZsize() + 2.5 * Math.cos(Math.toRadians(35.0));
		return length > shown + 16.0 ? shown : length;
	}
}

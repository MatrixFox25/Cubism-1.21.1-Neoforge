package dev.cubism.neoforge.client.compat.create_new_age.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.antarcticgardens.cna.content.electricity.connector.ElectricalConnectorRenderer;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A wire is drawn in the frame of the connector that it starts at. */
@Mixin(ElectricalConnectorRenderer.class)
public abstract class ElectricalConnectorRendererMixin {
	@WrapOperation(method = "renderConnection", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;toVector3f()Lorg/joml/Vector3f;"))
	private Vector3f cubism$endAcrossEdge(Vec3 end, Operation<Vector3f> original, @Local(name = "originPoint") Vec3 start) {
		return original.call(AcrossEdges.shown(Minecraft.getInstance().level, end, start));
	}

	@WrapOperation(method = "renderHand", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;toVector3f()Lorg/joml/Vector3f;"))
	private Vector3f cubism$handAcrossEdge(Vec3 end, Operation<Vector3f> original, @Local(name = "wireStart") Vec3 start) {
		return original.call(AcrossEdges.shown(Minecraft.getInstance().level, end, start));
	}

	@WrapOperation(method = "renderHand", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$distanceAcrossEdge(Vec3 first, Vec3 second, Operation<Double> original) {
		return original.call(first, AcrossEdges.shown(Minecraft.getInstance().level, second, first));
	}
}

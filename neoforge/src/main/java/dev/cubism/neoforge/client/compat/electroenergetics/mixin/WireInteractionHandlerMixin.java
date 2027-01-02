package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.wire.interaction.WireInteractionHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The look of the player is turned to the face of each wire. */
@Mixin(WireInteractionHandler.class)
public abstract class WireInteractionHandlerMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$distanceOnFace(Vec3 point, Vec3 eye, Operation<Double> original) {
		return original.call(point, AcrossEdges.shown(Minecraft.getInstance().level, eye, point));
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;contains(Lnet/minecraft/world/phys/Vec3;)Z"))
	private static boolean cubism$eyeOnFace(AABB wire, Vec3 eye, Operation<Boolean> original) {
		return original.call(wire, AcrossEdges.shown(Minecraft.getInstance().level, eye, wire.getCenter()));
	}

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;"))
	private static Optional<Vec3> cubism$lookOnFace(AABB wire, Vec3 eye, Vec3 target, Operation<Optional<Vec3>> original) {
		var level = Minecraft.getInstance().level;
		return original.call(wire, AcrossEdges.shown(level, eye, wire.getCenter()), AcrossEdges.shown(level, target, wire.getCenter()));
	}
}

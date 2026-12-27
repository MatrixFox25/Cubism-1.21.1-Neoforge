package dev.cubism.client.mixin.render;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CrossingCarts;
import net.minecraft.client.renderer.entity.MinecartRenderer;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A minecart on its way over the gap at an edge points along its way, see {@link CrossingCarts}. */
@Mixin(MinecartRenderer.class)
public abstract class AbstractMinecartRendererMixin {
	/** The pose of the cart that is drawn, from the rail lookup to the turns that follow it. */
	@Unique private float @Nullable [] cubism$pose;

	@WrapOperation(method = "render(Lnet/minecraft/world/entity/vehicle/AbstractMinecart;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getPos(DDD)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$rail(AbstractMinecart cart, double x, double y, double z, Operation<Vec3> original) {
		Vec3 pos = CrossingCarts.railPos(cart, x, y, z);
		this.cubism$pose = CrossingCarts.pose(cart, pos != null);
		return pos;
	}

	@WrapOperation(method = "render(Lnet/minecraft/world/entity/vehicle/AbstractMinecart;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;getPosOffs(DDDD)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$endOfRail(AbstractMinecart cart, double x, double y, double z, double offset, Operation<Vec3> original) {
		return CrossingCarts.railOffset(cart, x, y, z, offset);
	}

	@WrapOperation(method = "render(Lnet/minecraft/world/entity/vehicle/AbstractMinecart;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 0))
	private Quaternionf cubism$yaw(com.mojang.math.Axis axis, float degrees, Operation<Quaternionf> original) {
		return original.call(axis, this.cubism$pose == null ? degrees : 180.0F - this.cubism$pose[0]);
	}

	@WrapOperation(method = "render(Lnet/minecraft/world/entity/vehicle/AbstractMinecart;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
		at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;", ordinal = 1))
	private Quaternionf cubism$pitch(com.mojang.math.Axis axis, float degrees, Operation<Quaternionf> original) {
		return original.call(axis, this.cubism$pose == null ? degrees : -this.cubism$pose[1]);
	}
}

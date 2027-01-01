package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler;
import com.simibubi.create.content.logistics.depot.EjectorTargetHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The outline of a target on another face draws where the player sees that block. */
@Mixin({ArmInteractionPointHandler.class, EjectorTargetHandler.class})
public abstract class TargetOutlineMixin {
	@WrapOperation(method = {"drawOutline", "drawOutlines"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;move(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/AABB;"))
	private static AABB cubism$whereItShows(AABB box, BlockPos pos, Operation<AABB> original) {
		Minecraft minecraft = Minecraft.getInstance();
		return original.call(box, AcrossEdges.shown(minecraft.level, AcrossEdges.real(minecraft.level, pos), minecraft.player.blockPosition()));
	}
}

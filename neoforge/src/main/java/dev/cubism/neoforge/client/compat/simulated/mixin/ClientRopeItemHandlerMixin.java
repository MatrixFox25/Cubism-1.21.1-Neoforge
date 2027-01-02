package dev.cubism.neoforge.client.compat.simulated.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.simulated_team.simulated.content.items.rope.RopeItem.ClientRopeItemHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ClientRopeItemHandler.class, remap = false)
public abstract class ClientRopeItemHandlerMixin {
	/** The line of the rope to come starts where the first block shows from the one that the player points at. */
	@ModifyExpressionValue(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getCenter()Lnet/minecraft/world/phys/Vec3;", ordinal = 0))
	private static Vec3 cubism$startOverEdge(Vec3 start, @Local BlockHitResult hit) {
		return AcrossEdges.shown(Minecraft.getInstance().level, start, hit.getLocation());
	}
}

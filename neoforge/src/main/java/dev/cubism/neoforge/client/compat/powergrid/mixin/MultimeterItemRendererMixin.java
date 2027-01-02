package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.ryanhcode.sable.companion.SableCompanion;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.equipment.multimeter.MultimeterItemRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The leads of a multimeter go from the hand of the player to where the measured terminals show. */
@Mixin(MultimeterItemRenderer.class)
public abstract class MultimeterItemRendererMixin {
	@WrapOperation(method = "render(Lnet/createmod/catnip/render/SuperRenderTypeBuffer;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/phys/Vec3;)V",
		at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/SableCompanion;projectOutOfSubLevel(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$leadAcrossEdge(SableCompanion ships, Level level, Vec3 terminal, Operation<Vec3> original) {
		return AcrossEdges.shown(level, original.call(ships, level, terminal), Minecraft.getInstance().player.position());
	}
}

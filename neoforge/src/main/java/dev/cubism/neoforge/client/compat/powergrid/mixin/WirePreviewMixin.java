package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.SeamClient;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.createmod.catnip.render.SuperRenderTypeBuffer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.WirePreview;
import org.patryk3211.powergrid.electricity.wire.powercord.ICordEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The wire that the player is about to place shows as it will go over the edge. It is made in the frame of the face that it starts on. */
@Mixin(WirePreview.class)
public abstract class WirePreviewMixin {
	@Shadow
	private static int renderPath;
	@Shadow
	private static ICordEndpoint renderedCordEndpoint;
	@Shadow
	private static Vec3 renderedPos1;
	@Shadow
	private static Vec3 renderedPos2;
	@Unique
	private static Vec3 cubism$target;

	@ModifyVariable(method = "tick", name = "hitPoint", at = @At(value = "INVOKE", ordinal = 0, target = "Ldev/ryanhcode/sable/companion/SableCompanion;projectOutOfSubLevel(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$targetAcrossEdge(Vec3 target, @Local(name = "currentPos") Vec3 start) {
		cubism$target = target;
		return AcrossEdges.shown(Minecraft.getInstance().level, target, start);
	}

	/** A wire that will start at its second end hangs down on the face of that. */
	@Inject(method = "tick", at = @At("RETURN"))
	private static void cubism$hangAsPlaced(CallbackInfo ci) {
		ClientLevel level = Minecraft.getInstance().level;
		if (renderPath == 1 && EdgeWires.startsAtSecond(level, renderedPos1, cubism$target)) {
			renderedPos2 = AcrossEdges.shown(level, renderedPos1, cubism$target);
			renderedPos1 = cubism$target;
		}
	}

	@WrapMethod(method = "render")
	private static void cubism$onFaceOfStart(SuperRenderTypeBuffer buffer, PoseStack pose, ClientLevel level, LocalPlayer player, Vec3 camera, Operation<Void> original) {
		Vec3 start = renderPath == 0 ? null : renderPath == 3 ? renderedCordEndpoint.getExactPosition(level) : renderedPos1;
		int[] m = start == null ? null : AcrossEdges.motion(level, start, player.position());
		if (m == null) {
			original.call(buffer, pose, level, player, camera);
			return;
		}
		pose.pushPose();
		pose.mulPose(SeamClient.motionRotation(m));
		original.call(buffer, pose, level, player, AcrossEdges.shown(level, camera, start));
		pose.popPose();
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getRopeHoldPosition(F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$handAcrossEdge(LocalPlayer player, float partialTicks, Operation<Vec3> original) {
		return AcrossEdges.shown(player.level(), original.call(player, partialTicks), renderedCordEndpoint.getExactPosition(player.level()));
	}
}

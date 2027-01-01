package dev.cubism.neoforge.client.compat.createaddition.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mrh0.createaddition.energy.IWireNode;
import com.mrh0.createaddition.energy.WireType;
import com.mrh0.createaddition.rendering.WireNodeRenderer;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each connector draws its wires from itself, in the frame of its own face. */
@Mixin(WireNodeRenderer.class)
public abstract class WireNodeRendererMixin {
	@Unique
	private static BlockPos cubism$drawn = BlockPos.ZERO;

	@WrapOperation(method = {"render", "getRenderBoundingBox"}, at = @At(value = "INVOKE", target = "Lcom/mrh0/createaddition/energy/IWireNode;getNodePos(I)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$endAcrossEdge(IWireNode node, int index, Operation<BlockPos> original, @Local(argsOnly = true) BlockEntity connector) {
		BlockPos end = original.call(node, index);
		return end == null ? null : AcrossEdges.shown(connector.getLevel(), end, connector.getBlockPos());
	}

	/** The wire ends off the middle of a connector, on the side that faces up on its own face. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 1, target = "Lcom/mrh0/createaddition/energy/IWireNode;getNodeOffset(I)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$offsetAcrossEdge(IWireNode end, int index, Operation<Vec3> original, @Local(argsOnly = true) BlockEntity connector) {
		Vec3 offset = original.call(end, index);
		int[] m = AcrossEdges.motion(connector.getLevel(), end.getPos(), connector.getBlockPos());
		return m == null ? offset : SeamInteraction.rotate(m, offset);
	}

	@WrapOperation(method = {"render", "renderSubLevelAware"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getPosition(F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$playerAcrossEdge(LocalPlayer player, float partialTicks, Operation<Vec3> original, @Local(argsOnly = true) BlockEntity connector) {
		return AcrossEdges.shown(connector.getLevel(), original.call(player, partialTicks), Vec3.atCenterOf(connector.getBlockPos()));
	}

	@WrapOperation(method = "getRenderBoundingBox", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
	private AABB cubism$playerBoxAcrossEdge(LocalPlayer player, Operation<AABB> original, @Local(argsOnly = true) BlockEntity connector) {
		AABB box = original.call(player);
		int[] m = AcrossEdges.motion(player.level(), player.position(), Vec3.atCenterOf(connector.getBlockPos()));
		return m == null ? box : new AABB(SeamInteraction.move(m, box.getMinPosition()), SeamInteraction.move(m, box.getMaxPosition()));
	}

	@Inject(method = "wireRender(Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;FFFLcom/mrh0/createaddition/energy/WireType;FFFF)V", at = @At("HEAD"))
	private static void cubism$rememberConnector(BlockEntity connector, BlockPos end, PoseStack pose, MultiBufferSource buffers, float x, float y, float z,
		WireType type, float length, float downX, float downY, float downZ, CallbackInfo ci) {
		cubism$drawn = connector.getBlockPos();
	}

	@WrapOperation(method = "wirePart", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
	private static int cubism$lightOfFace(int block, int sky, Operation<Integer> original) {
		return FaceLightmaps.tag(original.call(block, sky), cubism$drawn);
	}
}

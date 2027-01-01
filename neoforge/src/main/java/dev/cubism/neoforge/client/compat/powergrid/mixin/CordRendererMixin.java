package dev.cubism.neoforge.client.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.powercord.AutoCordEndpoint;
import org.patryk3211.powergrid.electricity.wire.powercord.CordEntity;
import org.patryk3211.powergrid.electricity.wire.powercord.CordRenderer;
import org.patryk3211.powergrid.electricity.wire.powercord.SocketEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CordRenderer.class)
public abstract class CordRendererMixin {
	@WrapOperation(method = "render(Lorg/patryk3211/powergrid/electricity/wire/powercord/CordEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;position()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$distanceWhereSeen(LocalPlayer player, Operation<Vec3> original, @Local(argsOnly = true) CordEntity cord) {
		return EdgeWires.shown(cord.level(), original.call(player), cord.position());
	}

	@WrapOperation(method = "lambda$render$0", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LightTexture;pack(II)I"))
	private int cubism$lightOfFace(int block, int sky, Operation<Integer> original, @Local BlockPos pos) {
		return FaceLightmaps.tag(original.call(block, sky), pos);
	}

	@WrapOperation(method = {"lambda$render$0", "lambda$renderPreview$1"}, at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$strandAcrossEdge(BlockWireEndpoint strand, Level level, Operation<Vec3> original, @Local(argsOnly = true, ordinal = 0) Vec3 cord) {
		return EdgeWires.shown(level, original.call(strand, level), cord);
	}

	@WrapOperation(method = "lambda$render$0", at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/powercord/SocketEndpoint;getFacing(Lnet/minecraft/world/level/Level;)Lnet/minecraft/core/Direction;"))
	private Direction cubism$plugAcrossEdge(SocketEndpoint socket, Level level, Operation<Direction> original, @Local(argsOnly = true, ordinal = 0) Vec3 cord) {
		return AcrossEdges.turn(level, socket.getPosition(), BlockPos.containing(cord), original.call(socket, level));
	}

	@WrapOperation(method = "lambda$render$0", at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/powercord/AutoCordEndpoint;getPlugFacing()Lnet/minecraft/core/Direction;"))
	private Direction cubism$plugAcrossEdge(AutoCordEndpoint end, Operation<Direction> original, @Local(argsOnly = true) Level level, @Local(argsOnly = true, ordinal = 0) Vec3 cord) {
		Direction facing = original.call(end);
		return facing == null ? null : AcrossEdges.turn(level, end.getPosition(), BlockPos.containing(cord), facing);
	}
}

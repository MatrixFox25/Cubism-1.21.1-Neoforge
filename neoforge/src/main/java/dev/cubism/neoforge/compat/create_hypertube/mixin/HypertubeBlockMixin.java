package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.blocks.HypertubeBlock;
import com.pedrorok.hypertube.core.connection.BezierConnection;
import com.pedrorok.hypertube.core.connection.SimpleConnection;
import com.pedrorok.hypertube.core.connection.interfaces.ITubeConnectionEntity;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A tube that is placed joins the tubes and the curve that come over an edge. */
@Mixin(value = HypertubeBlock.class, remap = false)
public abstract class HypertubeBlockMixin {
	@WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private BlockEntity cubism$tubeOverEdge(Level level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	@WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/interfaces/ITubeConnectionEntity;getFacesConnectable()Ljava/util/List;"))
	private List<Direction> cubism$sidesOverEdge(ITubeConnectionEntity tube, Operation<List<Direction>> original, @Local(argsOnly = true) BlockPlaceContext context, @Local(ordinal = 0) BlockPos beside) {
		return EdgeTubes.sides(context.getLevel(), beside, original.call(tube));
	}

	@WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/blocks/HypertubeBlock;getPlacementFacing(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/core/Direction;"))
	private Direction cubism$placedFromOtherFace(Player player, Operation<Direction> original, @Local(argsOnly = true) BlockPlaceContext context) {
		return AcrossEdges.turn(player.level(), player.blockPosition(), context.getClickedPos(), original.call(player));
	}

	@WrapOperation(method = "setPlacedBy", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/blocks/HypertubeBlock;getPlacementFacing(Lnet/minecraft/world/entity/player/Player;)Lnet/minecraft/core/Direction;"))
	private Direction cubism$continuedFromOtherFace(Player player, Operation<Direction> original, @Local(argsOnly = true) BlockPos pos) {
		return AcrossEdges.turn(player.level(), player.blockPosition(), pos, original.call(player));
	}

	@WrapOperation(method = "setPlacedBy", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;of(Lcom/pedrorok/hypertube/core/connection/SimpleConnection;Lcom/pedrorok/hypertube/core/connection/SimpleConnection;)Lcom/pedrorok/hypertube/core/connection/BezierConnection;"))
	private BezierConnection cubism$overEdge(SimpleConnection from, SimpleConnection to, Operation<BezierConnection> original, @Local(argsOnly = true) Level level) {
		return original.call(from, EdgeTubes.shown(level, from, to));
	}

	@WrapOperation(method = "setPlacedBy", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/BezierConnection;getToPos()Lcom/pedrorok/hypertube/core/connection/SimpleConnection;"))
	private SimpleConnection cubism$endOnOwnFace(BezierConnection curve, Operation<SimpleConnection> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.end(level, curve);
	}
}

package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What the mod looks up past an edge is an anchor of the next face. */
@Mixin(targets = {
	"dev.silvergold.simulatedcoasters.track.BezierBankBlend", "dev.silvergold.simulatedcoasters.track.CoasterAnchorBezierOptimizer",
	"dev.silvergold.simulatedcoasters.track.CoasterAnchorCoplanarPlane", "dev.silvergold.simulatedcoasters.track.CoasterBezierHandleEdit",
	"dev.silvergold.simulatedcoasters.track.CoasterBezierRailFrames", "dev.silvergold.simulatedcoasters.track.CoasterCircularLoopPlacement",
	"dev.silvergold.simulatedcoasters.track.CoasterCurveDyeInteraction", "dev.silvergold.simulatedcoasters.track.CoasterHalfCirclePlacement",
	"dev.silvergold.simulatedcoasters.track.CoasterOpenEndExtension", "dev.silvergold.simulatedcoasters.track.CoasterQuarterCirclePlacement",
	"dev.silvergold.simulatedcoasters.track.CoasterTrackAnchorFirstFromCurvePayload", "dev.silvergold.simulatedcoasters.track.CoasterTrackPlacement",
	"dev.silvergold.simulatedcoasters.track.anchor.AnchorPeerCurveDestroyPayload", "dev.silvergold.simulatedcoasters.track.anchor.AnchorPeerFakeTracks",
	"dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlock", "dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity",
	"dev.silvergold.simulatedcoasters.track.cart.CoasterCartMidTrackPlacement", "dev.silvergold.simulatedcoasters.track.chainlift.ChainLiftCommitPayload",
	"dev.silvergold.simulatedcoasters.track.chainlift.ChainLiftKineticConflict", "dev.silvergold.simulatedcoasters.track.chainlift.ChainLiftRemovePayload",
	"dev.silvergold.simulatedcoasters.track.chainlift.ChainLiftShaftAxis", "dev.silvergold.simulatedcoasters.track.chainlift.ChainLiftShaftCyclePayload",
	"dev.silvergold.simulatedcoasters.track.graph.CoasterPathGraphManager", "dev.silvergold.simulatedcoasters.track.graph.CoasterPathTraceEndpoints",
	"dev.silvergold.simulatedcoasters.track.graph.CoasterTrackPropagator"
}, remap = false)
public abstract class AnchorLookupsMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"), require = 0)
	private static BlockEntity cubism$anchorOfLevel(Level level, BlockPos pos, Operation<BlockEntity> original) {
		return EdgeCoasters.anchor(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 0)
	private static BlockState cubism$stateOfLevel(Level level, BlockPos pos, Operation<BlockState> original) {
		return EdgeCoasters.state(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"), require = 0)
	private static BlockEntity cubism$anchorOfServerLevel(ServerLevel level, BlockPos pos, Operation<BlockEntity> original) {
		return EdgeCoasters.anchor(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 0)
	private static BlockState cubism$stateOfServerLevel(ServerLevel level, BlockPos pos, Operation<BlockState> original) {
		return EdgeCoasters.state(level, pos, original.call(level, pos));
	}
}

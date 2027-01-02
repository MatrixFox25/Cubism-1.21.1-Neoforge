package dev.cubism.neoforge.client.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** As {@code AnchorLookupsMixin}, for what the client draws and picks. */
@Mixin(targets = {
	"dev.silvergold.simulatedcoasters.SimulatedCoastersClient", "dev.silvergold.simulatedcoasters.client.track.AnchorPeerCurveFlywheelPos",
	"dev.silvergold.simulatedcoasters.client.track.AnchorPeerCurveOutlineSupport", "dev.silvergold.simulatedcoasters.client.track.AnchorPeerCurvePick",
	"dev.silvergold.simulatedcoasters.client.track.BezierHandleDragManager", "dev.silvergold.simulatedcoasters.client.track.BezierHandleEditMode",
	"dev.silvergold.simulatedcoasters.client.track.BezierHandleOverlay", "dev.silvergold.simulatedcoasters.client.track.ChainLiftAnchorOutlineClient",
	"dev.silvergold.simulatedcoasters.client.track.CoasterConnectedAnchorBreakClient", "dev.silvergold.simulatedcoasters.client.track.CoasterCurveRailInstancing",
	"dev.silvergold.simulatedcoasters.client.track.CoasterCurveSelectionOutlineRenderer", "dev.silvergold.simulatedcoasters.client.track.CoasterTrackAnchorGirderModel",
	"dev.silvergold.simulatedcoasters.client.track.CoasterTrackAnchorJunctionPlate", "dev.silvergold.simulatedcoasters.client.track.CoasterTrackOpenEndpointOutlineClient",
	"dev.silvergold.simulatedcoasters.client.track.CoasterWrenchCurveAnchorOutlineClient", "dev.silvergold.simulatedcoasters.track.anchor.AnchorJunctionVisualRefresh"
}, remap = false)
public abstract class ClientAnchorLookupsMixin {
	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"), require = 0)
	private static BlockEntity cubism$anchorOfLevel(Level level, BlockPos pos, Operation<BlockEntity> original) {
		return EdgeCoasters.anchor(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 0)
	private static BlockState cubism$stateOfLevel(Level level, BlockPos pos, Operation<BlockState> original) {
		return EdgeCoasters.state(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"), require = 0)
	private static BlockEntity cubism$anchorOfClientLevel(ClientLevel level, BlockPos pos, Operation<BlockEntity> original) {
		return EdgeCoasters.anchor(level, pos, original.call(level, pos));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"), require = 0)
	private static BlockState cubism$stateOfClientLevel(ClientLevel level, BlockPos pos, Operation<BlockState> original) {
		return EdgeCoasters.state(level, pos, original.call(level, pos));
	}
}

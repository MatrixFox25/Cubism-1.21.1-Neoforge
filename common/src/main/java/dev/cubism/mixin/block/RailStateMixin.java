package dev.cubism.mixin.block;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamRails;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RailState;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import java.util.List;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A rail takes its shape from the rails next to it. A rail across an edge cannot turn 90 degrees and read as air, so
 * a rail at an edge ignored the rail of the next face. It counts as a neighbor here when it can take the connection,
 * and once placed, the rail turns the rail across to point at the edge. Each rail keeps the shapes of its own face.
 */
@Mixin(RailState.class)
public abstract class RailStateMixin {
	@Shadow @Final private Level level;
	@Shadow @Final private BlockPos pos;
	@Shadow private BlockState state;
	@Shadow @Final private List<BlockPos> connections;

	@Shadow
	private boolean hasConnection(BlockPos railPos) {
		throw new AssertionError();
	}

	/** The layout of the server level of this rail, or null: rails across an edge are joined only on the server. */
	@Unique
	private @Nullable SeamLayout cubism$layout() {
		return this.level instanceof ServerLevel serverLevel ? SeamLayout.of(serverLevel) : null;
	}

	/**
	 * Vanilla drops each connection that has no rail joined back, then lets a rail with a free end join a new
	 * neighbor. The joined rail across the edge reads as air, so a new neighbor pulled the rail away from the edge.
	 */
	@Inject(method = "removeSoftConnections", at = @At("RETURN"))
	private void cubism$keepEdgeConnections(CallbackInfo ci) {
		SeamLayout layout = this.cubism$layout();
		if (layout == null) {
			return;
		}
		ServerLevel serverLevel = (ServerLevel) this.level;
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BlockPos next = this.pos.relative(way);
			BlockPos across = !this.hasConnection(next) && SeamRails.railShapeEnds(this.state, way) ? SeamRails.railMeeting(serverLevel, layout, this.pos, way) : null;
			if (across != null && SeamRails.railShapeEnds(serverLevel.getBlockState(across), SeamRails.towardEdge(layout, this.pos, across))) {
				this.connections.add(next);
			}
		}
	}

	@Inject(method = "hasNeighborRail", at = @At("RETURN"), cancellable = true)
	private void cubism$railAcrossEdge(BlockPos railPos, CallbackInfoReturnable<Boolean> cir) {
		SeamLayout layout = cir.getReturnValueZ() ? null : this.cubism$layout();
		if (layout == null) {
			return;
		}
		ServerLevel serverLevel = (ServerLevel) this.level;
		Direction way = Direction.getNearest(railPos.getX() - this.pos.getX(), 0, railPos.getZ() - this.pos.getZ());
		BlockPos across = SeamRails.railMeeting(serverLevel, layout, this.pos, way);
		if (across != null && SeamRails.railCanMeet(serverLevel, layout, across, SeamRails.towardEdge(layout, this.pos, across))) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "place", at = @At("RETURN"))
	private void cubism$meetRailsAcrossEdge(boolean hasSignal, boolean first, RailShape defaultShape, CallbackInfoReturnable<RailState> cir) {
		SeamLayout layout = this.cubism$layout();
		if (layout == null) {
			return;
		}
		ServerLevel serverLevel = (ServerLevel) this.level;
		for (Direction way : Direction.Plane.HORIZONTAL) {
			BlockPos across = SeamRails.railShapeEnds(this.state, way) ? SeamRails.railMeeting(serverLevel, layout, this.pos, way) : null;
			if (across != null) {
				SeamRails.meetRail(serverLevel, layout, across, SeamRails.towardEdge(layout, this.pos, across));
			}
		}
	}
}

package dev.cubism.neoforge.compat.simulatedcoasters;

import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.SeamInteraction;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * An anchor of the next face, as it shows in the frame of this one. The level has no such block entity. The mod reads its
 * tracks as those of any other anchor, and all that it changes goes to the anchor itself.
 */
public final class ShownAnchor extends CoasterAnchorpointBlockEntity {
	private final CoasterAnchorpointBlockEntity real;
	private final int[] motion;

	public ShownAnchor(CoasterAnchorpointBlockEntity real, BlockPos pos, BlockState state, int[] back) {
		super(pos, state);
		this.real = real;
		this.motion = back;
		this.setLevel(real.getLevel());
		((TurnedAnchor) (Object) this).cubism$showAs(real, EdgeCurve.inverse(back));
	}

	public CoasterAnchorpointBlockEntity real() {
		return this.real;
	}

	private BlockPos own(BlockPos pos) {
		return EdgeCoasters.move(this.motion, pos);
	}

	private BezierConnection own(BezierConnection curve) {
		return EdgeCoasters.move(this.motion, curve);
	}

	@Override
	public void setChanged() {
		if (this.real != null) {
			((TurnedAnchor) (Object) this).cubism$giveBack(this.real, this.motion);
		}
	}

	@Override
	public void notifyUpdate() {
		this.real.notifyUpdate();
	}

	@Override
	public void syncAnchorVisualBlockStateDeferred() {
		this.real.syncAnchorVisualBlockStateDeferred();
	}

	@Override
	public void putAnchorPeerCurve(ServerLevel level, BlockPos peer, BezierConnection curve) {
		this.real.putAnchorPeerCurve(level, this.own(peer), this.own(curve));
	}

	@Override
	public void overwriteReciprocalForPeerCurve(BlockPos peer, BezierConnection primary) {
		this.real.overwriteReciprocalForPeerCurve(this.own(peer), this.own(primary));
	}

	@Override
	public void dropReciprocalPeerCurve(BlockPos peer) {
		this.real.dropReciprocalPeerCurve(this.own(peer));
	}

	@Override
	public void removeAnchorPeerCurve(ServerLevel level, BlockPos peer) {
		this.real.removeAnchorPeerCurve(level, this.own(peer));
	}

	@Override
	public void detachAllConnections(ServerLevel level) {
		this.real.detachAllConnections(level);
	}

	@Override
	public boolean setPeerCurveTieredTints(BlockPos peer, int rail, int beam) {
		return this.real.setPeerCurveTieredTints(this.own(peer), rail, beam);
	}

	@Override
	public void setJointBankRadians(float radians) {
		super.setJointBankRadians(radians);
		this.real.setJointBankRadians(radians);
	}

	@Override
	public void setLiftBlocks(float blocks) {
		super.setLiftBlocks(blocks);
		this.real.setLiftBlocks(blocks);
	}

	@Override
	public void clearLift() {
		this.real.clearLift();
	}

	@Override
	public void setOpenEndExtensionBlocks(float blocks) {
		super.setOpenEndExtensionBlocks(blocks);
		this.real.setOpenEndExtensionBlocks(blocks);
	}

	@Override
	public void clearOpenEndExtension() {
		this.real.clearOpenEndExtension();
	}

	@Override
	public void setChainLiftShaft(Direction.Axis axis) {
		this.real.setChainLiftShaft(SeamInteraction.rotate(this.motion, Direction.get(Direction.AxisDirection.POSITIVE, axis)).getAxis());
	}

	@Override
	public boolean cycleChainLiftShaftAxis() {
		return this.real.cycleChainLiftShaftAxis();
	}

	@Override
	public void clearChainLiftShaft() {
		this.real.clearChainLiftShaft();
	}
}

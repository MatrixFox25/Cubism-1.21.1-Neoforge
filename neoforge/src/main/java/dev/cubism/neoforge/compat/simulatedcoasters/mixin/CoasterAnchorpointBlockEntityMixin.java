package dev.cubism.neoforge.compat.simulatedcoasters.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.trains.track.BezierConnection;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.simulatedcoasters.EdgeCoasters;
import dev.cubism.neoforge.compat.simulatedcoasters.ShownAnchor;
import dev.cubism.neoforge.compat.simulatedcoasters.TurnedAnchor;
import dev.cubism.seam.SeamInteraction;
import dev.silvergold.simulatedcoasters.track.CoasterPeerCurveHandleLengths;
import dev.silvergold.simulatedcoasters.track.anchor.CoasterAnchorpointBlockEntity;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CoasterAnchorpointBlockEntity.class)
public abstract class CoasterAnchorpointBlockEntityMixin extends KineticBlockEntity implements TurnedAnchor {
	@Shadow @Final private Map<BlockPos, BezierConnection> anchorPeerCurves;
	@Shadow @Final private Map<BlockPos, Integer> anchorPeerCurveRailDiffuseRgb;
	@Shadow @Final private Map<BlockPos, Integer> anchorPeerCurveBeamDiffuseRgb;
	@Shadow private float jointBankRadians;
	@Shadow private float liftBlocks;
	@Shadow private float openEndExtensionBlocks;
	@Shadow private Direction.Axis chainLiftShaftAxis;

	/** The mod asks for an anchor many times a frame. */
	@Unique private final Map<BlockPos, ShownAnchor> cubism$shown = new HashMap<>();
	/** The tracks that a view had at first. */
	@Unique private Map<BlockPos, BezierConnection> cubism$taken = Map.of();

	private CoasterAnchorpointBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public CoasterAnchorpointBlockEntity cubism$shownAt(BlockPos pos, BlockState state) {
		ShownAnchor shown = this.cubism$shown.get(pos);
		if (shown == null || shown.getBlockState() != state) {
			shown = new ShownAnchor((CoasterAnchorpointBlockEntity) (Object) this, pos, state, AcrossEdges.motion(this.level, pos, this.worldPosition));
			this.cubism$shown.put(pos, shown);
		}
		return shown;
	}

	@Override
	public void cubism$showAs(CoasterAnchorpointBlockEntity real, int[] motion) {
		CoasterAnchorpointBlockEntityMixin from = (CoasterAnchorpointBlockEntityMixin) (Object) real;
		from.anchorPeerCurves.forEach((peer, curve) -> this.anchorPeerCurves.put(EdgeCoasters.move(motion, peer), EdgeCoasters.move(motion, curve)));
		from.anchorPeerCurveRailDiffuseRgb.forEach((peer, color) -> this.anchorPeerCurveRailDiffuseRgb.put(EdgeCoasters.move(motion, peer), color));
		from.anchorPeerCurveBeamDiffuseRgb.forEach((peer, color) -> this.anchorPeerCurveBeamDiffuseRgb.put(EdgeCoasters.move(motion, peer), color));
		this.jointBankRadians = from.jointBankRadians;
		this.liftBlocks = from.liftBlocks;
		this.openEndExtensionBlocks = from.openEndExtensionBlocks;
		this.chainLiftShaftAxis = from.chainLiftShaftAxis == null ? null
			: SeamInteraction.rotate(motion, Direction.get(Direction.AxisDirection.POSITIVE, from.chainLiftShaftAxis)).getAxis();
		this.cubism$taken = Map.copyOf(this.anchorPeerCurves);
	}

	@Override
	public void cubism$giveBack(CoasterAnchorpointBlockEntity real, int[] motion) {
		boolean changed = false;
		for (Map.Entry<BlockPos, BezierConnection> track : this.anchorPeerCurves.entrySet()) {
			if (this.cubism$taken.get(track.getKey()) != track.getValue()) {
				((CoasterAnchorpointBlockEntityMixin) (Object) real).anchorPeerCurves.put(EdgeCoasters.move(motion, track.getKey()), EdgeCoasters.move(motion, track.getValue()));
				changed = true;
			}
		}
		if (changed) {
			this.cubism$taken = Map.copyOf(this.anchorPeerCurves);
			real.setChanged();
		}
	}

	@Override
	public void setChanged() {
		super.setChanged();
		this.cubism$shown.clear();
	}

	@Inject(method = "read", at = @At("TAIL"))
	private void cubism$showAnew(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
		this.cubism$shown.clear();
	}

	/** The lengths of the handles are kept for each of the two frames, and the mod drops only those of the end that it breaks. */
	@Inject(method = "dropReciprocalPeerCurve", at = @At("HEAD"))
	private void cubism$dropLengths(BlockPos peer, CallbackInfo ci) {
		BezierConnection curve = this.anchorPeerCurves.get(peer);
		if (curve != null && EdgeCoasters.pastEdge(this.level, peer)) {
			CoasterPeerCurveHandleLengths.removeEdge(curve);
		}
	}

	/** A view has no block of its own. */
	@WrapOperation(method = "syncAnchorVisualBlockState", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;I)Z"))
	private boolean cubism$ownBlock(Level level, BlockPos pos, BlockState state, int flags, Operation<Boolean> original) {
		return !EdgeCoasters.pastEdge(level, pos) && original.call(level, pos, state, flags);
	}
}

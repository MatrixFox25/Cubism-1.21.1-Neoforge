package dev.cubism.neoforge.compat.create_optical.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_optical.TurnedBeam;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.lpcamors.optical.blocks.optical_source.BeamHelper;
import net.lpcamors.optical.blocks.optical_source.GenericOpticalSourceBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A beam goes straight on over an edge. Its sections stay in the frame of the face of its source, which also draws them,
 * and each block that the beam meets gets it in its own frame.
 */
@Mixin(GenericOpticalSourceBlockEntity.class)
public abstract class GenericOpticalSourceBlockEntityMixin extends BlockEntity {
	private GenericOpticalSourceBlockEntityMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	/** A block of another face that splits the beam sends the new one from its own frame. */
	@WrapMethod(method = "propagate")
	private void cubism$inFrameOfSource(BeamHelper.BeamProperties beam, BlockPos from, int range, Operation<Void> original) {
		original.call(TurnedBeam.turn(this.level, from, this.worldPosition, beam), AcrossEdges.shown(this.level, from, this.worldPosition), range);
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$blockAcrossEdge(Level level, BlockPos pos, Operation<BlockState> original) {
		return original.call(level, AcrossEdges.real(level, pos));
	}

	@WrapOperation(method = "*", at = {
		@At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity$IBeamActivator;onRemoveBeam(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;)V"),
		@At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity$IBeamActivator;onReceiveBeam(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;)V"),
		@At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity$IBeamActivator;onUpdateBeam(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;)V")
	})
	private void cubism$beamOnFaceOfBlock(GenericOpticalSourceBlockEntity.IBeamActivator block, Level level, BlockState state, BlockPos pos, BeamHelper.BeamProperties beam, Operation<Void> original) {
		BlockPos real = AcrossEdges.real(level, pos);
		original.call(block, level, state, real, TurnedBeam.turn(level, this.worldPosition, real, beam));
	}

	@WrapOperation(method = "propagate", at = @At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity$IBeamActivator;canReceive(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;)Z"))
	private boolean cubism$beamOnFaceOfReceiver(GenericOpticalSourceBlockEntity.IBeamActivator block, Level level, BlockState state, BlockPos pos, BeamHelper.BeamProperties beam, Operation<Boolean> original) {
		BlockPos real = AcrossEdges.real(level, pos);
		return original.call(block, level, state, real, TurnedBeam.turn(level, this.worldPosition, real, beam));
	}

	@WrapOperation(method = "propagate", at = @At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity$IBeamActivator;transformProperties(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/BlockPos;Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;Lnet/lpcamors/optical/blocks/optical_source/GenericOpticalSourceBlockEntity;I)Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;"))
	private BeamHelper.BeamProperties cubism$beamFromFaceOfBlock(GenericOpticalSourceBlockEntity.IBeamActivator block, Level level, BlockState state, BlockPos pos, BeamHelper.BeamProperties beam,
		GenericOpticalSourceBlockEntity source, int range, Operation<BeamHelper.BeamProperties> original) {
		BlockPos real = AcrossEdges.real(level, pos);
		return TurnedBeam.turn(level, real, this.worldPosition,
			original.call(block, level, state, real, TurnedBeam.turn(level, this.worldPosition, real, beam), source, range));
	}

	@WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BeamProperties;incideOnBlock(Lnet/lpcamors/optical/blocks/optical_source/BeamHelper$BlockContext;)V"))
	private static void cubism$workOnFaceOfBlock(BeamHelper.BeamProperties beam, BeamHelper.BlockContext block, Operation<Void> original) {
		original.call(beam, new BeamHelper.BlockContext(block.level(), block.state(), AcrossEdges.real(block.level(), block.pos())));
	}

	@WrapOperation(method = "addSection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
	private List<Entity> cubism$entitiesAcrossEdge(Level level, Entity except, AABB beam, Operation<List<Entity>> original) {
		SeamLayout layout = SeamLayout.of(level);
		return layout == null ? original.call(level, except, beam)
			: SeamInteraction.acrossSeams(layout, this.worldPosition.getX(), this.worldPosition.getZ(), beam, area -> original.call(level, except, area));
	}

	@WrapOperation(method = "addSection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$entityOnFaceOfSource(Entity entity, Operation<BlockPos> original) {
		return AcrossEdges.shown(this.level, original.call(entity), this.worldPosition);
	}
}

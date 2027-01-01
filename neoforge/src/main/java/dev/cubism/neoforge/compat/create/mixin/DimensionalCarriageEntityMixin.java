package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CarriageTurn;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Carriage.DimensionalCarriageEntity.class)
public abstract class DimensionalCarriageEntityMixin {
	@Shadow
	public Vec3 positionAnchor;

	/** The carriage goes into the frame of the next face with its last pose and all who ride on it. */
	@WrapMethod(method = "alignEntity")
	private void cubism$turnOverEdge(CarriageContraptionEntity entity, Operation<Void> original) {
		SeamLayout layout = AcrossEdges.layout(entity.level());
		// Only the client clears the mark of a new entity.
		boolean isNew = entity.level().isClientSide() && entity.firstPositionUpdate;
		int from = layout == null || this.positionAnchor == null || isNew ? -1 : CubeTracks.face(layout, entity.position());
		int to = from < 0 ? -1 : CubeTracks.face(layout, this.positionAnchor);
		CarriageTurn turn = to < 0 || to == from ? null : new CarriageTurn(layout, entity, from, to);
		original.call(entity);
		if (turn != null && CubeTracks.face(layout, entity.position()) == to) {
			turn.apply();
		}
	}

	/** A carriage with a player waits for the chunk ahead of it. Over an edge that is one of the next face. */
	@WrapOperation(method = "alignEntity", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/CarriageEntityHandler;isActiveChunk(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean cubism$chunkAhead(Level level, BlockPos ahead, Operation<Boolean> original, CarriageContraptionEntity entity) {
		SeamLayout layout = AcrossEdges.layout(level);
		boolean crosses = layout != null && CubeTracks.face(layout, entity.position()) != CubeTracks.face(layout, this.positionAnchor);
		return original.call(level, crosses ? BlockPos.containing(this.positionAnchor) : ahead);
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.createmod.catnip.data.Pair;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** The carriages of a train on an edge are on two faces, and their distances are measured in the frame of one. */
@Mixin(Train.class)
public abstract class TrainMixin {
	@Shadow
	public List<Carriage> carriages;

	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$gapOverEdge(Vec3 leading, Vec3 trailing, Operation<Double> original, Level level, @Local(ordinal = 0) ResourceKey<Level> dimension) {
		return original.call(leading, CubeTracks.shown(SeamLayout.ofAnyLevel(dimension), trailing, leading));
	}

	@WrapOperation(method = "collideWithOtherTrains", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/Train;findCollidingTrain(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/resources/ResourceKey;)Lnet/createmod/catnip/data/Pair;"))
	private Pair<Train, Vec3> cubism$carriageOverEdge(Train train, Level level, Vec3 start, Vec3 end, ResourceKey<Level> dimension, Operation<Pair<Train, Vec3>> original) {
		return original.call(train, level, start, CubeTracks.shown(SeamLayout.ofAnyLevel(dimension), end, start), dimension);
	}

	@WrapOperation(method = "findCollidingTrain", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/TravellingPoint;getPosition(Lcom/simibubi/create/content/trains/graph/TrackGraph;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$otherOverEdge(TravellingPoint point, TrackGraph graph, Operation<Vec3> original, Level level, Vec3 start, Vec3 end, ResourceKey<Level> dimension) {
		return CubeTracks.shown(SeamLayout.ofAnyLevel(dimension), original.call(point, graph), start);
	}

	/** Taken apart, a train becomes blocks along one straight line, so all of it must be on one face. */
	@ModifyReturnValue(method = "canDisassemble", at = @At("RETURN"))
	private boolean cubism$onOneFace(boolean can) {
		if (!can) {
			return false;
		}
		CarriageContraptionEntity first = this.carriages.getFirst().anyAvailableEntity();
		SeamLayout layout = AcrossEdges.layout(first.level());
		return layout == null || this.carriages.stream().allMatch(carriage ->
			CubeTracks.face(layout, carriage.anyAvailableEntity().position()) == CubeTracks.face(layout, first.position()));
	}
}

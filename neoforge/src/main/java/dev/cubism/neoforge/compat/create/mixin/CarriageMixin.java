package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.seam.SeamInteraction;
import net.createmod.catnip.data.Couple;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(Carriage.class)
public abstract class CarriageMixin {
	@Shadow
	private Map<ResourceKey<Level>, Carriage.DimensionalCarriageEntity> entities;

	/** A train in a portal stops before a second one. An edge of the cube is none. */
	@WrapOperation(method = "travel", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/entity/TravellingPoint;travel(Lcom/simibubi/create/content/trains/graph/TrackGraph;DLcom/simibubi/create/content/trains/entity/TravellingPoint$ITrackSelector;Lcom/simibubi/create/content/trains/entity/TravellingPoint$IEdgePointListener;Lcom/simibubi/create/content/trains/entity/TravellingPoint$ITurnListener;Lcom/simibubi/create/content/trains/entity/TravellingPoint$IPortalListener;)D"))
	private double cubism$edgeIsNoPortal(TravellingPoint point, TrackGraph graph, double distance, TravellingPoint.ITrackSelector selector,
			TravellingPoint.IEdgePointListener points, TravellingPoint.ITurnListener turns, TravellingPoint.IPortalListener portals, Operation<Double> original) {
		TravellingPoint.IPortalListener real = nodes -> !CubeTracks.meetAtEdge(nodes.getFirst(), nodes.getSecond()) && portals.test(nodes);
		return original.call(point, graph, distance, selector, points, turns, real);
	}

	/**
	 * The two bogeys of a carriage on an edge stand on two faces. The carriage hangs in the frame of the face where it lies
	 * flatter: it pitches down over the edge up to 45 degrees, and comes up again in the frame of the next face.
	 */
	@Inject(method = "updateContraptionAnchors", at = @At("TAIL"))
	private void cubism$oneFrame(CallbackInfo ci) {
		this.entities.forEach((dimension, dce) -> {
			SeamLayout layout = SeamLayout.ofAnyLevel(dimension);
			Couple<Vec3> anchors = dce.rotationAnchors;
			if (layout == null || dce.positionAnchor == null || anchors == null || anchors.getFirst() == null || anchors.getSecond() == null) {
				return;
			}
			Vec3 leading = anchors.getFirst();
			Vec3 trailing = anchors.getSecond();
			int leadingFace = CubeTracks.face(layout, leading);
			int trailingFace = CubeTracks.face(layout, trailing);
			int face = CubeTracks.face(layout, dce.positionAnchor);
			if (leadingFace < 0 || trailingFace < 0 || face < 0 || leadingFace == trailingFace && face == leadingFace) {
				return;
			}
			double steepHere = Math.abs(leading.y - CubeTracks.shown(layout, trailing, leading).y);
			double steepThere = Math.abs(trailing.y - CubeTracks.shown(layout, leading, trailing).y);
			Vec3 frame = steepHere <= steepThere ? leading : trailing;
			// A new pair: the client keeps the old one for its easing.
			dce.rotationAnchors = Couple.create(CubeTracks.shown(layout, leading, frame), CubeTracks.shown(layout, trailing, frame));
			dce.positionAnchor = CubeTracks.shown(layout, dce.positionAnchor, frame);
		});
	}
}

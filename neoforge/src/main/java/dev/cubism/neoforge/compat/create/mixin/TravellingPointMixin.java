package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TravellingPoint.class)
public abstract class TravellingPointMixin {
	@WrapOperation(method = "getPositionWithOffset", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/graph/TrackEdge;getNormal(Lcom/simibubi/create/content/trains/graph/TrackGraph;D)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$leanOverEdge(TrackEdge edge, TrackGraph graph, double t, Operation<Vec3> original) {
		return CubeTracks.up(graph, edge, t, original.call(edge, graph, t));
	}
}

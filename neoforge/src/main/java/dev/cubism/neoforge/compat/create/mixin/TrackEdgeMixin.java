package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNode;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Create gives the link between two dimensions no length and no place between its ends, and so is a link over an edge. */
@Mixin(TrackEdge.class)
public abstract class TrackEdgeMixin {
	@Shadow
	public TrackNode node1;

	@Shadow
	public TrackNode node2;

	@ModifyReturnValue(method = "isInterDimensional", at = @At("RETURN"))
	private boolean cubism$overEdge(boolean interDimensional) {
		return interDimensional || CubeTracks.meetAtEdge(this.node1.getLocation(), this.node2.getLocation());
	}

	/** The clients look for the way a train took by the directions of the tracks, so the link goes on as the tracks at its ends do. */
	@WrapMethod(method = "getDirection")
	private Vec3 cubism$directionOverEdge(boolean fromFirst, Operation<Vec3> original) {
		if (!CubeTracks.meetAtEdge(this.node1.getLocation(), this.node2.getLocation())) {
			return original.call(fromFirst);
		}
		return fromFirst ? CubeTracks.wayOver(this.node1.getLocation(), false) : CubeTracks.wayOver(this.node2.getLocation(), true);
	}
}

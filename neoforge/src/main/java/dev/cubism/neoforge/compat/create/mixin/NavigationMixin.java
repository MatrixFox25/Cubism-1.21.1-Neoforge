package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Navigation.class)
public abstract class NavigationMixin {
	/**
	 * The search for a route tries the tracks closest to the station first and takes the first way it finds. In storage
	 * the next face is far off, so it took a long way on one face before a short one over an edge.
	 */
	@WrapOperation(method = "search(DDZLjava/util/ArrayList;Lcom/simibubi/create/content/trains/entity/Navigation$StationTest;)V",
		at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/graph/TrackNodeLocation;getLocation()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$placeOnCube(TrackNodeLocation node, Operation<Vec3> original) {
		return CubeTracks.onCube(node, original.call(node));
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.actors.seat.SeatEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import dev.cubism.seam.CrossesItself;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A piston, bearing or track sets the place of its contraption each tick, and a crossing would pull it back and forth. */
@Mixin(AbstractContraptionEntity.class)
public abstract class AbstractContraptionEntityMixin implements CrossesItself {
	/** Create adds the center of a block to the place of a rider and later sets the rider an eighth lower, both straight up and down. */
	@Unique
	private static final double CUBISM$SEAT = 0.125 - 0.5;

	@Shadow
	public abstract Vec3 applyRotation(Vec3 localPos, float partialTicks);

	/**
	 * Create hangs a rider straight down from the top of its seat. On a carriage that leans over an edge, down is another way
	 * once the carriage is in the frame of the next face, and the rider jumped by a block, with a jolt of the view. There the
	 * rider sits along the up of the carriage, which is the same in both frames.
	 */
	@ModifyReturnValue(method = "getPassengerPosition", at = @At("RETURN"))
	private Vec3 cubism$seatOverEdge(Vec3 place, Entity passenger, float partialTicks) {
		Entity self = (Entity) (Object) this;
		SeamLayout layout = place == null || !(self instanceof CarriageContraptionEntity) ? null : AcrossEdges.layout(self.level());
		double part = layout == null ? 0.0 : CubeTracks.nearEdge(layout, self.position());
		if (part == 0.0) {
			return place;
		}
		double height = passenger.getBoundingBox().getYsize() + CUBISM$SEAT - SeatEntity.getCustomEntitySeatOffset(passenger);
		Vec3 up = this.applyRotation(EdgeCurve.UP, partialTicks);
		return place.add(EdgeCurve.UP.subtract(up).scale(part * height));
	}
}

package dev.cubism.neoforge.compat.create;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.client.compat.create.ClientRider;
import dev.cubism.neoforge.compat.create.mixin.CarriageContraptionEntityAccessor;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/** A carriage that goes from the frame of one face into that of the next. It shows at the same place before and after. */
public final class CarriageTurn {
	private final CarriageContraptionEntity carriage;
	private final int from;
	private final int to;
	private final int[] motion;
	private final Vec3 before;
	private final Vec3 way;
	private final Map<Entity, SeamCrossing.Turned> riders = new HashMap<>();

	public CarriageTurn(SeamLayout layout, CarriageContraptionEntity carriage, int from, int to) {
		this.carriage = carriage;
		this.from = from;
		this.to = to;
		this.motion = layout.motion(from, to);
		this.before = carriage.position();
		this.way = way(carriage.yaw, carriage.pitch);
		for (Entity rider : carriage.getIndirectPassengers()) {
			if (!(rider instanceof Player)) {
				this.riders.put(rider, SeamCrossing.turned(layout, rider, to));
			}
		}
	}

	/** The way that a carriage points, by the angles that Create gives it. */
	private static Vec3 way(float yaw, float pitch) {
		double level = Math.cos(Math.toRadians(pitch));
		return new Vec3(-Math.cos(Math.toRadians(yaw)) * level, -Math.sin(Math.toRadians(pitch)), -Math.sin(Math.toRadians(yaw)) * level);
	}

	public void apply() {
		Vec3 last = SeamInteraction.move(this.motion, this.before);
		this.carriage.xo = this.carriage.xOld = last.x;
		this.carriage.yo = this.carriage.yOld = last.y;
		this.carriage.zo = this.carriage.zOld = last.z;
		Vec3 turned = SeamInteraction.rotate(this.motion, this.way);
		this.carriage.prevYaw = (float) Math.toDegrees(Math.atan2(turned.z, turned.x)) + 180.0F;
		this.carriage.prevPitch = (float) -Math.toDegrees(Math.atan2(turned.y, turned.horizontalDistance()));
		if (!this.carriage.level().isClientSide()) {
			((CarriageContraptionEntityAccessor) this.carriage).cubism$setServerPrevPos(last);
		}
		this.riders.forEach((rider, place) -> {
			rider.setYRot(place.yRot());
			rider.setYHeadRot(place.yRot());
			rider.setYBodyRot(place.yRot());
		});
		// A player turns its own look, on its client, and the server follows with the next movement.
		if (this.carriage.level().isClientSide()) {
			ClientRider.carriedAcross(this.carriage, this.from, this.to, this.before.y);
		}
	}
}

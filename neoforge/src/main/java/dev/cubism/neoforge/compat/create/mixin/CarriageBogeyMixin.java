package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.seam.SeamInteraction;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The two wheels of a bogey can stand on two faces, and the bogey can stand on another face than its carriage hangs in. */
@Mixin(CarriageBogey.class)
public abstract class CarriageBogeyMixin {
	@Shadow
	public Carriage carriage;

	@Shadow
	LerpedFloat wheelAngle;

	@Shadow
	LerpedFloat yaw;

	@Shadow
	LerpedFloat pitch;

	/** The face of the carriage at the last tick. */
	@Unique
	private int cubism$face = -1;

	@Shadow
	public abstract TravellingPoint leading();

	@Shadow
	public abstract TravellingPoint trailing();

	@Shadow
	public abstract ResourceKey<Level> getDimension();

	@Unique
	private SeamLayout cubism$layout() {
		ResourceKey<Level> dimension = this.getDimension();
		return dimension == null ? null : SeamLayout.ofAnyLevel(dimension);
	}

	@WrapOperation(method = "getStress", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$wheelsOverEdge(Vec3 leading, Vec3 trailing, Operation<Double> original) {
		return original.call(leading, CubeTracks.shown(this.cubism$layout(), trailing, leading));
	}

	@WrapOperation(method = "getAnchorPosition(Z)Lnet/minecraft/world/phys/Vec3;", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$middleOverEdge(Vec3 leading, Vec3 trailing, Operation<Vec3> original) {
		return original.call(leading, CubeTracks.shown(this.cubism$layout(), trailing, leading));
	}

	/**
	 * Create takes the yaw of a bogey from the level part of its way. A bogey that is still on the last face stands upright
	 * in the frame of the next one, where its way has no level part, and it spun. Its up gives the yaw then.
	 */
	@WrapMethod(method = "updateAngles")
	private void cubism$anglesOverEdge(CarriageContraptionEntity entity, double moved, Operation<Void> original) {
		original.call(entity, moved);
		SeamLayout layout = AcrossEdges.layout(entity.level());
		if (layout == null || this.carriage.train.derailed || this.leading().edge == null || this.trailing().edge == null
			|| !entity.level().dimension().equals(this.getDimension())) {
			return;
		}
		int face = CubeTracks.face(layout, entity.position());
		Vec3 leading = this.leading().getPosition(this.carriage.train.graph);
		Vec3 trailing = this.trailing().getPosition(this.carriage.train.graph);
		int leadingFace = CubeTracks.face(layout, leading);
		int trailingFace = CubeTracks.face(layout, trailing);
		boolean turned = this.cubism$face >= 0 && this.cubism$face != face;
		this.cubism$face = face;
		if (face < 0 || leadingFace < 0 || trailingFace < 0) {
			return;
		}
		if (leadingFace != face || trailingFace != face) {
			Vec3 way = CubeTracks.shown(layout, leading, entity.position()).subtract(CubeTracks.shown(layout, trailing, entity.position())).normalize();
			Vec3 up = SeamInteraction.rotate(layout.motion(leadingFace, face), new Vec3(0.0, 1.0, 0.0))
				.add(SeamInteraction.rotate(layout.motion(trailingFace, face), new Vec3(0.0, 1.0, 0.0))).normalize();
			double x = way.x * up.y - up.x * way.y;
			double z = way.z * up.y - up.z * way.y;
			this.pitch.setValue(Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
			this.yaw.setValue(-Math.toDegrees(Math.atan2(z, x)) - 90.0);
		}
		if (turned) {
			// The last angles were those in the frame of the other face, and the frames of this tick blend from them.
			this.pitch.setValue(this.pitch.getValue());
			this.yaw.setValue(this.yaw.getValue());
		}
	}
}

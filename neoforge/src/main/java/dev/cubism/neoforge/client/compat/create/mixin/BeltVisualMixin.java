package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityVisual;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltVisual;
import com.simibubi.create.content.kinetics.base.RotatingInstance;
import com.simibubi.create.content.processing.burner.ScrollInstance;
import com.simibubi.create.foundation.render.AllInstanceTypes;
import dev.cubism.neoforge.client.compat.create.EdgeBeltModel;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import java.util.List;
import net.createmod.catnip.render.SpriteShiftEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeltVisual.class)
public abstract class BeltVisualMixin extends KineticBlockEntityVisual<BeltBlockEntity> {
	@Shadow
	@Final
	@Mutable
	protected ScrollInstance[] belts;

	@Unique
	private boolean cubism$bent;

	private BeltVisualMixin(VisualizationContext context, BeltBlockEntity belt, float partialTick) {
		super(context, belt, partialTick);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$bentModel(VisualizationContext context, BeltBlockEntity belt, float partialTick, CallbackInfo ci) {
		List<EdgeBeltModel.Piece> pieces = EdgeBeltModel.pieces(belt);
		if (pieces == null) {
			return;
		}
		for (ScrollInstance flat : this.belts) {
			flat.delete();
		}
		this.belts = new ScrollInstance[pieces.size()];
		for (int i = 0; i < this.belts.length; i++) {
			this.belts[i] = this.instancerProvider().instancer(AllInstanceTypes.SCROLLING, EdgeBeltModel.shadedAsFace(pieces.get(i))).createInstance();
			this.cubism$set(this.belts[i], pieces.get(i));
		}
		this.cubism$bent = true;
	}

	@WrapMethod(method = "setup")
	private ScrollInstance cubism$setBent(ScrollInstance instance, boolean bottom, SpriteShiftEntry texture, Operation<ScrollInstance> original) {
		List<EdgeBeltModel.Piece> pieces = this.cubism$bent ? EdgeBeltModel.pieces(this.blockEntity) : null;
		if (pieces == null) {
			return original.call(instance, bottom, texture);
		}
		for (int i = 0; i < this.belts.length; i++) {
			if (this.belts[i] == instance) {
				this.cubism$set(instance, pieces.get(i));
			}
		}
		return instance;
	}

	@Unique
	private void cubism$set(ScrollInstance instance, EdgeBeltModel.Piece piece) {
		instance.setSpriteShift(EdgeBeltModel.texture(this.blockEntity, piece), 1.0F, BeltVisual.SCROLL_FACTOR_OTHERWISE)
			.position(this.getVisualPosition())
			.rotation(piece.turn())
			.speed(0.0F, piece.speed() * BeltVisual.MAGIC_SCROLL_MULTIPLIER)
			.offset(0.0F, piece.bottom() ? BeltVisual.SCROLL_OFFSET_BOTTOM : BeltVisual.SCROLL_OFFSET_OTHERWISE)
			.colorRgb(RotatingInstance.colorFromBE(this.blockEntity));
		if (piece.over() && piece.bottom()) {
			// Without the light of Flywheel the lower side would be as bright as the upper one.
			instance.color(140, 140, 140);
		}
		instance.setChanged();
	}
}

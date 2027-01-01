package dev.cubism.neoforge.compat.powergrid.mixin;

import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.IWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.WireEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockWireEntity.class)
public abstract class BlockWireEntityMixin extends WireEntity {
	private BlockWireEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	/** A wire that is turned around, split or cut gives a new one, which can start past the edge that the old one went over. */
	@Inject(method = "bakeBoundingBoxes", at = @At("HEAD"))
	private void cubism$startOnOwnFace(CallbackInfo ci) {
		if (!this.level().isClientSide && !this.isAddedToLevel()) {
			EdgeWires.startOnOwnFace((BlockWireEntity) (Object) this);
		}
	}

	/** The start of a wire moves on by one piece when its block breaks. Past the edge, the wire starts from its other end instead. */
	@Inject(method = "endpointRemoved", at = @At("TAIL"))
	private void cubism$startWithinWedge(IWireEndpoint endpoint, CallbackInfo ci) {
		BlockWireEntity wire = (BlockWireEntity) (Object) this;
		if (!this.level().isClientSide && !wire.segments.isEmpty() && EdgeWires.otherFace(wire) >= 0) {
			wire.flip();
		}
	}
}

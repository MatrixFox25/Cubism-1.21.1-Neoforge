package dev.cubism.neoforge.compat.powergrid.mixin;

import dev.cubism.seam.CrossesItself;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.patryk3211.powergrid.electricity.wire.BaseWireEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A wire has its place from its ends. It must not cross an edge as a body does, and with no physics it does not wait for the
 * chunks across the edge, which took a look at every block around a long wire each tick.
 */
@Mixin(BaseWireEntity.class)
public abstract class BaseWireEntityMixin extends Entity implements CrossesItself {
	private BaseWireEntityMixin(EntityType<?> type, Level level) {
		super(type, level);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$staysAtItsEnds(CallbackInfo ci) {
		this.noPhysics = true;
	}
}

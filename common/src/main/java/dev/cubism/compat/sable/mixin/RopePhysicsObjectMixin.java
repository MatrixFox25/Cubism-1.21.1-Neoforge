package dev.cubism.compat.sable.mixin;

import java.util.EnumMap;
import java.util.Map;
import dev.cubism.compat.sable.RopeEnds;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.api.physics.object.rope.RopePhysicsObject;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RopePhysicsObject.class, remap = false)
public abstract class RopePhysicsObjectMixin implements RopeEnds {
	@Unique private final Map<RopeHandle.AttachmentPoint, End> cubism$ends = new EnumMap<>(RopeHandle.AttachmentPoint.class);

	@Override
	public Map<RopeHandle.AttachmentPoint, End> cubism$ends() {
		return this.cubism$ends;
	}

	@Inject(method = "setAttachment", at = @At("HEAD"))
	private void cubism$noteEnd(RopeHandle.AttachmentPoint point, Vector3dc location, ServerSubLevel ship, CallbackInfo ci) {
		this.cubism$ends.put(point, new End(new Vector3d(location), ship));
	}
}

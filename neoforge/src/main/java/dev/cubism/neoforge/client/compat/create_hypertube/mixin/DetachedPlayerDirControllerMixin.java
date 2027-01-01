package dev.cubism.neoforge.client.compat.create_hypertube.mixin;

import com.pedrorok.hypertube.core.camera.DetachedPlayerDirController;
import dev.cubism.neoforge.client.compat.create_hypertube.RideLook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = DetachedPlayerDirController.class, remap = false)
public abstract class DetachedPlayerDirControllerMixin {
	@Shadow
	private float yaw;
	@Shadow
	private float pitch;
	@Shadow
	private float targetYaw;
	@Shadow
	private float targetPitch;

	@Unique
	private final RideLook cubism$look = new RideLook();

	@Inject(method = {"followDirection", "tickPlayerDirection"}, at = @At("HEAD"))
	private void cubism$turnOverEdge(CallbackInfo ci) {
		int[] m = this.cubism$look.crossed();
		if (m == null) {
			return;
		}
		float[] now = RideLook.turn(m, this.yaw, this.pitch);
		float[] target = RideLook.turn(m, this.targetYaw, this.targetPitch);
		this.yaw = now[0];
		this.pitch = now[1];
		this.targetYaw = target[0];
		this.targetPitch = target[1];
	}
}

package dev.cubism.client.mixin.sky;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.render.CubeClouds;
import dev.cubism.client.render.CubeSky;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;

/**
 * Places the sun, moon and stars where the one sun of the cube stands in the sky of the camera face. Vanilla turns them
 * about one fixed axis; on the cube the axis is tilted and differs per face. Sky colors come from the local time.
 * In 1.21.1 the level renderer draws the sky itself, so this is a mixin into it.
 */
@Mixin(LevelRenderer.class)
public abstract class SkyRendererMixin {
	@Shadow
	@Final
	private static ResourceLocation MOON_LOCATION;
	@Shadow
	@Final
	private static ResourceLocation SUN_LOCATION;
	@Shadow
	private @Nullable ClientLevel level;
	@Shadow
	private @Nullable VertexBuffer starBuffer;
	@Shadow
	@Final
	private Minecraft minecraft;

	/** Before the fog, which takes its color from the time of the camera. */
	@Inject(method = "renderLevel", at = @At("HEAD"))
	private void cubism$extractSky(
		DeltaTracker tracker, boolean outline, Camera camera, GameRenderer renderer, LightTexture lightTexture, Matrix4f view, Matrix4f projection, CallbackInfo ci
	) {
		ClientLevel level = this.level;
		SeamLayout layout = level == null ? null : SeamLayout.of(level);
		CubeSky.setCelestial(null);
		Entity body = camera.getEntity();
		Vec3 position = camera.getPosition();
		if (layout == null) {
			CubeSky.setSurfaceUp(null, position);
			CubeSky.setFlatScroll(position);
			CubeSky.extractNone();
			return;
		}
		float partialTicks = tracker.getGameTimeDeltaPartialTick(true);
		Vec3 focus = body == null ? position : CubeFlight.timeFocus(body, partialTicks);
		CubeSky.setSurfaceUp(layout, focus);
		CubeSky.setCubeFrame(layout, position, new Vector3f(0.0F, 1.0F, 0.0F).rotate(CubeFlight.viewFrame(body, partialTicks)));
		CubeTime.setView(level, focus);
		double ticks = CubeTime.clockTicks(level) + partialTicks;
		if (level.effects().skyType() == DimensionSpecialEffects.SkyType.NORMAL) {
			CubeSky.setCelestial(CubeTime.celestial(layout, layout.regionOfX(Mth.floor(position.x)), ticks));
		}
		CubeSky.extract(level, position, focus, ticks);
	}

	@WrapMethod(method = "renderSky")
	private void cubism$renderSky(
		Matrix4f view, Matrix4f projection, float partialTicks, Camera camera, boolean foggy, Runnable skyFog, Operation<Void> original
	) {
		if (!CubeSky.active() || CubeSky.celestial() == null) {
			original.call(view, projection, partialTicks, camera, foggy, skyFog);
			return;
		}
		skyFog.run();
		FogType fluid = camera.getFluidInCamera();
		boolean blind = camera.getEntity() instanceof LivingEntity living && (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS));
		if (!foggy && !blind && fluid != FogType.POWDER_SNOW && fluid != FogType.LAVA) {
			CubeSky.render(this.level, view, projection, partialTicks, this.starBuffer, SUN_LOCATION, MOON_LOCATION);
		}
	}

	/** Each face has its own layer of clouds. */
	@WrapMethod(method = "renderClouds")
	private void cubism$renderClouds(
		PoseStack poseStack, Matrix4f view, Matrix4f projection, float partialTicks, double x, double y, double z, Operation<Void> original
	) {
		ClientLevel level = this.level;
		float height = level.effects().getCloudHeight();
		SeamLayout layout = CubeSky.active() && !Float.isNaN(height) ? SeamLayout.of(level) : null;
		// Vanilla cuts its clouds at the edge of the 32 cells around the camera, four times the distance of the terrain at most.
		float end = Math.max(this.minecraft.gameRenderer.getRenderDistance() * 2.0F, 512.0F);
		if (!CubeClouds.render(layout, view, projection, level.getCloudColor(partialTicks), this.minecraft.options.getCloudsType(), height + 0.33F,
			new Vec3(x, y, z), end, level.getGameTime(), partialTicks)) {
			original.call(poseStack, view, projection, partialTicks, x, y, z);
		}
	}
}

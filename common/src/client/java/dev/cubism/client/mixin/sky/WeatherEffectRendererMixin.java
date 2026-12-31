package dev.cubism.client.mixin.sky;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.IrisLink;
import dev.cubism.client.render.CubeWeather;
import dev.cubism.cube.SeamLayout;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Weather over the neighbor faces near the camera, leaning toward the rounded surface. See {@link CubeWeather}. */
@Mixin(LevelRenderer.class)
public abstract class WeatherEffectRendererMixin {
	@Shadow
	@Final
	private static ResourceLocation RAIN_LOCATION;
	@Shadow
	@Final
	private static ResourceLocation SNOW_LOCATION;
	@Shadow
	private @Nullable ClientLevel level;
	@Shadow
	private int ticks;

	@WrapMethod(method = "renderSnowAndRain")
	private void cubism$leanColumns(LightTexture light, float partialTicks, double x, double y, double z, Operation<Void> original) {
		SeamLayout layout = SeamClient.layout;
		if (layout == null || SeamLayout.of(this.level) == null) {
			original.call(light, partialTicks, x, y, z);
			return;
		}
		float intensity = this.level.getRainLevel(partialTicks);
		if (intensity <= 0.0F) {
			return;
		}
		Vec3 camera = new Vec3(x, y, z);
		int radius = Minecraft.useFancyGraphics() ? 10 : 5;
		List<CubeWeather.Column> rain = new ArrayList<>();
		List<CubeWeather.Column> snow = new ArrayList<>();
		CubeWeather.gather(this.level, layout, camera, radius, this.ticks, partialTicks, rain, snow);
		light.turnOnLightLayer();
		RenderSystem.disableCull();
		RenderSystem.enableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.depthMask(Minecraft.useShaderTransparency() || SeamClient.IRIS && IrisLink.rainWritesDepth());
		RenderSystem.setShader(GameRenderer::getParticleShader);
		cubism$draw(RAIN_LOCATION, layout, rain, camera, 1.0F, radius, intensity);
		cubism$draw(SNOW_LOCATION, layout, snow, camera, 0.8F, radius, intensity);
		RenderSystem.enableCull();
		RenderSystem.disableBlend();
		light.turnOffLightLayer();
	}

	@Unique
	private static void cubism$draw(ResourceLocation texture, SeamLayout layout, List<CubeWeather.Column> columns, Vec3 camera, float alpha, int radius, float intensity) {
		if (columns.isEmpty()) {
			return;
		}
		RenderSystem.setShaderTexture(0, texture);
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
		CubeWeather.addColumns(builder, layout, columns, camera, alpha, radius, intensity);
		MeshData mesh = builder.build();
		if (mesh != null) {
			BufferUploader.drawWithShader(mesh);
		}
	}
}

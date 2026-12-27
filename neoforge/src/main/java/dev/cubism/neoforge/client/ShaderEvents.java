package dev.cubism.neoforge.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.CubismMod;
import dev.cubism.client.render.CubeClouds;
import dev.cubism.client.render.CubeSky;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Loads the shaders of the cube with those of vanilla, again at each reload of the resources. */
@EventBusSubscriber(modid = CubismMod.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class ShaderEvents {
	private ShaderEvents() {
	}

	@SubscribeEvent
	public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
		// The callbacks run once all of them loaded, one after the other.
		ShaderInstance[] sky = new ShaderInstance[3];
		register(event, "air", DefaultVertexFormat.POSITION, shader -> sky[0] = shader);
		register(event, "air_blit", DefaultVertexFormat.POSITION, shader -> sky[1] = shader);
		register(event, "planet", DefaultVertexFormat.POSITION_COLOR, shader -> {
			sky[2] = shader;
			CubeSky.setShaders(sky[0], sky[1], sky[2]);
		});
		register(event, "clouds", DefaultVertexFormat.POSITION_COLOR, CubeClouds::setShader);
	}

	private static void register(RegisterShadersEvent event, String name, VertexFormat format, java.util.function.Consumer<ShaderInstance> loaded) throws IOException {
		event.registerShader(new ShaderInstance(event.getResourceProvider(), net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, name), format), loaded);
	}
}

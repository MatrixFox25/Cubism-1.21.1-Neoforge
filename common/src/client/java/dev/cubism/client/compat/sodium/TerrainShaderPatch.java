package dev.cubism.client.compat.sodium;

import com.mojang.logging.LogUtils;
import dev.cubism.client.render.FaceLightmaps;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * The terrain vertex shader of Sodium reads its light from a lightmap with one row of faces. This reads it from the stacked
 * lightmap of {@link FaceLightmaps}. The vertices of Sodium have no free bits for the weights that light.glsl reads, so they
 * are worked out here in the same way, from the place of the vertex in the frame of its face (see {@link FaceLightBlend}).
 */
public final class TerrainShaderPatch {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final String SAMPLER = "uniform sampler2D u_LightTex; // The light map texture sampler";
	private static final String LIGHT = "    v_Color = _vert_color * texture(u_LightTex, _vert_tex_light_coord);";

	private TerrainShaderPatch() {}

	public static String patch(ResourceLocation location, String source) {
		if (!location.getNamespace().equals("sodium") || !location.getPath().equals("blocks/block_layer_opaque.vsh")) {
			return source;
		}
		String text = source.replace("\r\n", "\n");
		if (!text.contains(SAMPLER) || !text.contains(LIGHT)) {
			LOGGER.warn("Cubism could not patch the terrain shader of Sodium: the light of the terrain will be wrong");
			return source;
		}
		text = text.replace(SAMPLER, SAMPLER + "\nuniform int u_CubismFace;\nuniform vec4 u_CubismCamera;\n\n" + FaceLightmaps.SHADER_FUNCTION);
		return text.replace(LIGHT, "    v_Color = _vert_color * cubism_light(u_LightTex, _vert_tex_light_coord, position, u_CubismFace, u_CubismCamera);");
	}
}

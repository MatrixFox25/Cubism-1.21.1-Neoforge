package dev.cubism.client.compat.sodium;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

/**
 * The terrain vertex shader of Sodium reads its light from a lightmap with one row of faces. This reads it from the stacked
 * lightmap of {@link dev.cubism.client.render.FaceLightmaps}: the light of the face and of the faces across its nearer edges,
 * with a weight that grows toward the diagonal to each of them and is half at the diagonal, so both faces of an edge get the
 * same light there. The vertices of Sodium have no free bits for the weights that light.glsl reads, so they are worked out
 * here in the same way, from the place of the vertex in the frame of its face (see {@link FaceLightBlend}).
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
		text = text.replace(SAMPLER, SAMPLER + "\n" + String.join("\n",
			"uniform int u_CubismFace;",
			"uniform vec4 u_CubismCamera;",
			"",
			"vec4 cubism_row(vec2 coord, int slot, int maps) {",
			"    return texture(u_LightTex, vec2(coord.x, (coord.y + float(slot)) / float(maps)));",
			"}",
			"",
			"vec4 cubism_light(vec3 position) {",
			"    int maps = textureSize(u_LightTex, 0).y / 16;",
			"    if (maps <= 1) {",
			"        return texture(u_LightTex, _vert_tex_light_coord);",
			"    }",
			"    vec2 coord = clamp(_vert_tex_light_coord, vec2(0.5 / 16.0), vec2(15.5 / 16.0));",
			"    if (u_CubismFace < 0) {",
			"        return cubism_row(coord, 0, maps);",
			"    }",
			"    vec3 local = u_CubismCamera.xyz + position;",
			"    vec2 weight = 0.5 * (1.0 - clamp((local.yy - abs(local.xz)) / u_CubismCamera.w, 0.0, 1.0));",
			"    int base = 1 + u_CubismFace * 5;",
			// The face keeps what the nearer edge leaves it.
			"    float own = 1.0 - max(weight.x, weight.y);",
			"    vec4 light = cubism_row(coord, base, maps) * own",
			"        + cubism_row(coord, base + (local.x >= 0.0 ? 1 : 2), maps) * weight.x",
			"        + cubism_row(coord, base + (local.z >= 0.0 ? 3 : 4), maps) * weight.y;",
			"    return light / (own + weight.x + weight.y);",
			"}"));
		return text.replace(LIGHT, "    v_Color = _vert_color * cubism_light(position);");
	}
}

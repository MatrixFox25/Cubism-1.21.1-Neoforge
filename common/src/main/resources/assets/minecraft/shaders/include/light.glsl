#version 150

#define MINECRAFT_LIGHT_POWER   (0.6)
#define MINECRAFT_AMBIENT_LIGHT (0.4)

vec4 minecraft_mix_light(vec3 lightDir0, vec3 lightDir1, vec3 normal, vec4 color) {
    float light0 = max(0.0, dot(lightDir0, normal));
    float light1 = max(0.0, dot(lightDir1, normal));
    float lightAccum = min(1.0, (light0 + light1) * MINECRAFT_LIGHT_POWER + MINECRAFT_AMBIENT_LIGHT);
    return vec4(color.rgb * lightAccum, color.a);
}

// Cubism: the lightmap can be the one of the camera over, for each face of the cube, its own and the ones across its +X,
// -X, +Z and -Z edges, and then the steps to full sunlight, 16 rows each. The bits that the light leaves free then say the face of a vertex of the terrain,
// its nearer edges in x and in z and their weights (see FaceLightmaps#tagTerrain), so it blends toward the diagonals.
vec4 cubism_row(sampler2D lightMap, vec2 coord, int slot, int maps) {
    return texture(lightMap, vec2(coord.x, (coord.y + float(min(slot, maps - 1))) / float(maps)));
}

vec4 minecraft_sample_lightmap(sampler2D lightMap, ivec2 uv) {
    vec2 coord = clamp((uv & 0xFF) / 256.0, vec2(0.5 / 16.0), vec2(15.5 / 16.0));
    int maps = textureSize(lightMap, 0).y / 16;
    if (maps <= 1) {
        return texture(lightMap, coord);
    }
    // Without the mark of the terrain, the slot of an entity or a block entity is what is over the sky light.
    if ((uv.y & 0x8000) == 0) {
        return cubism_row(lightMap, coord, (uv.y >> 8) & 127, maps);
    }
    int base = 1 + (((uv.y >> 8) & 7) - 1) * 5;
    float wx = float((uv.x >> 8) & 31) / 62.0;
    float wz = float(((uv.x >> 13) & 7) | (((uv.y >> 13) & 3) << 3)) / 62.0;
    // The face keeps what the nearer edge leaves it.
    float own = 1.0 - max(wx, wz);
    vec4 light = cubism_row(lightMap, coord, base, maps) * own
        + cubism_row(lightMap, coord, base + 1 + ((uv.y >> 11) & 1), maps) * wx
        + cubism_row(lightMap, coord, base + 3 + ((uv.y >> 12) & 1), maps) * wz;
    return light / (own + wx + wz);
}

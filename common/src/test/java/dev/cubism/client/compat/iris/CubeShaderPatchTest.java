package dev.cubism.client.compat.iris;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** The edits match on whole lines of the pack, and one that finds nothing leaves the pack broken without a word. */
class CubeShaderPatchTest {
	private static String patch(String file, String source) {
		return CubeShaderPatch.patch(Path.of("shaders", file), source);
	}

	@Test
	void turnsTheLightVolumeInBothWordingsOfThePack() {
		String plain = patch("program/shadowcomp.glsl", "\tivec3 previousPos = pos - posOffset;\r\n");
		String cast = patch("program/shadowcomp.glsl", "\tivec3 previousPos = pos - ivec3(posOffset);\n");
		assertTrue(plain.contains("cubism_crossTurn"));
		assertEquals(cast, plain);
	}

	@Test
	void definesTheCloudShadowBeforeItsUse() {
		for (String parameters : new String[] {"vec3 playerPos", "vec3 playerPos, vec3 worldGeoNormal"}) {
			String source = patch("lib/lighting/cloudShadows.glsl",
				"    float GetCloudShadow(" + parameters + ") {\n        vec3 worldPos = playerPos + cameraPosition;\n    }\n");
			int defined = source.indexOf("float cubismCloudShadowLayer(");
			int used = source.indexOf("= cubismCloudShadowLayer(");
			assertTrue(defined >= 0 && defined < used, parameters);
		}
	}

	@Test
	void keepsDistantWaterBeforeTheSky() {
		String fade = "if (depthT == 1.0) color.a *= smoothstep(far, far * 0.9, lViewPos);\n";
		String patched = patch("lib/materials/specificMaterials/translucents/water.glsl", "                    " + fade);
		assertTrue(patched.contains("if (cubism_active == 0)\n") && patched.endsWith(fade));
	}

	@Test
	void leavesOtherPacksAlone() {
		String source = "float shadow = 1.0;\n";
		assertEquals(source, patch("lib/common.glsl", source));
		CubeShaderPatch.finishPack();
		assertFalse(CubeShaderPatch.active());
	}
}

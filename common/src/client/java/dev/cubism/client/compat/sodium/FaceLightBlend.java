package dev.cubism.client.compat.sodium;

import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import net.caffeinemc.mods.sodium.client.render.viewport.CameraTransform;

/**
 * Tells the patched terrain shader for one draw (see {@link TerrainShaderPatch}) which face it draws and where the camera is
 * in the frame of that face. The width of the blend is the one the local time uses at an edge.
 */
public interface FaceLightBlend {
	void cubism$setFace(int face, float cameraX, float cameraY, float cameraZ, float width);

	static void bind(FaceLightBlend shader, CameraTransform camera) {
		SeamLayout layout = SeamClient.layout;
		int face = SeamFaces.currentFace();
		if (layout == null || face < 0 || face >= SeamLayout.FACES.length) {
			shader.cubism$setFace(-1, 0.0F, 0.0F, 0.0F, 1.0F);
		} else {
			shader.cubism$setFace(face, (float) (camera.x - layout.offsetX(face)), (float) (camera.y - layout.centerY), (float) camera.z, (float) CubeTime.EDGE_BLEND);
		}
	}
}

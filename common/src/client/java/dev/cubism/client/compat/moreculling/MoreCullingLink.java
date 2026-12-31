package dev.cubism.client.compat.moreculling;

import ca.fxco.moreculling.MoreCulling;
import ca.fxco.moreculling.config.MoreCullingConfig;

/** Calls into More Culling. Only reached when More Culling is installed. */
public final class MoreCullingLink {
	private MoreCullingLink() {}

	/**
	 * Draws the bodies of the other faces with the culls of More Culling off that go by the camera. They compare it with
	 * the stored position, which can lie on the other side, so a sign on the next face lost its text.
	 */
	public static void withoutCameraCulls(Runnable draw) {
		MoreCullingConfig config = MoreCulling.CONFIG;
		boolean signs = config.signTextCulling, maps = config.itemFrameMapCulling, beams = config.beaconBeamCulling;
		boolean far = config.useItemFrameLOD, sides = config.useItemFrame3FaceCulling;
		config.signTextCulling = config.itemFrameMapCulling = config.beaconBeamCulling = false;
		config.useItemFrameLOD = config.useItemFrame3FaceCulling = false;
		try {
			draw.run();
		} finally {
			config.signTextCulling = signs;
			config.itemFrameMapCulling = maps;
			config.beaconBeamCulling = beams;
			config.useItemFrameLOD = far;
			config.useItemFrame3FaceCulling = sides;
		}
	}
}

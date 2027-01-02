package dev.cubism.client.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;

/**
 * Draws the planet as another mod shows it, for a camera high over the cube. A mod that lets players leave to a dimension of
 * its own gives one to {@link CubeSky#setSpaceView}, so that the planet looks the same on both sides of the way out. The
 * stars and the sun stay those of Cubism. With a shader pack none of this is used.
 */
public interface SpaceView {
	/**
	 * How much of its view shows, asked once each frame: with 0, Cubism draws all as before. In between, the air and the moon
	 * of Cubism fade out. With 1 they are gone, and the planet of Cubism too.
	 *
	 * @param height of the camera over the rounded cube, in blocks
	 */
	float share(ClientLevel level, double height);

	/**
	 * Draws the planet and its air over the stars, the sun and the planet of Cubism. The depth buffer is empty, and has to be
	 * empty again after it.
	 *
	 * @param view   turns from the axes of the cube, which are those of the UP face, to the view. It does not move.
	 * @param camera from the center of the cube, in the axes of the cube
	 * @param sun    the direction to the sun, in the axes of the cube
	 * @param share  from the last call of {@link #share}, more than 0
	 */
	void draw(ClientLevel level, Matrix4f view, Matrix4f projection, Vec3 camera, Vector3fc sun, float share);
}

package dev.cubism.client.compat.iris;

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL20;

/**
 * Shader packs read the world through one frame per frame: the gbuffer and shadow model view matrices and the camera
 * position. A face drawn folded next to the camera face keeps its own up in its storage frame, but in the frame of the
 * camera face its ground faces sideways, and a pack lights it as a wall. While a folded face draws, the program of the
 * pack gets the matrices and camera position of that face, so its ground is up. View space does not change, so the sun,
 * the shadow lookup and the screen position stay the same. Only load this class when Iris is present.
 *
 * <p>Iris 1.8 writes the values of the camera face each time that it sets a program up, so nothing is put back after a
 * folded face.
 */
public final class IrisFaceUniforms {
	private static final String[] MATRICES = {"gbufferModelView", "gbufferPreviousModelView", "shadowModelView"};
	private static final String[] INVERSES = {"gbufferModelViewInverse", "shadowModelViewInverse"};
	private static final String[] POSITIONS = {"cameraPosition", "previousCameraPosition"};

	/**
	 * A region of Distant Horizons that drops nothing: min X, max X, min Z, max Z, then the camera relative to the center
	 * of the face, see DhFaces.
	 */
	static final float[] NO_REGION = {-1.0E30F, 1.0E30F, -1.0E30F, 1.0E30F, 0, 0, 0, 0};

	/** The motion {@code s_camera = R s_face + t} of the face that draws, or null outside a folded face. */
	private static int @Nullable [] motion;
	/** The region of the face whose LODs draw, see IrisDhRegionMixin. */
	private static float[] region = NO_REGION;
	/** The values of the camera face in each program that drew since the first folded face of this draw. */
	private static final Int2ObjectOpenHashMap<Values> CAMERA_FACE = new Int2ObjectOpenHashMap<>();

	private IrisFaceUniforms() {}

	public static void beginFace(int[] faceMotion) {
		beginFace(faceMotion, NO_REGION);
	}

	/** For the LODs of Distant Horizons, whose sections reach past the region of the face. */
	public static void beginFace(int[] faceMotion, float[] faceRegion) {
		motion = faceMotion;
		region = faceRegion;
	}

	public static void endFaces() {
		motion = null;
		region = NO_REGION;
		CAMERA_FACE.clear();
	}

	public static int @Nullable [] motion() {
		return motion;
	}

	/** Runs with the program bound, after Iris has written the values of the camera face into it. */
	public static void onSetup(int program) {
		if (motion != null) {
			CAMERA_FACE.computeIfAbsent(program, Values::new).apply();
		}
	}

	/** Turns the frame of the camera face into the one of a folded face, as the matrix of the draw is turned. */
	public static Matrix4f turn(int[] m) {
		return new Matrix4f(m[0], m[3], m[6], 0, m[1], m[4], m[7], 0, m[2], m[5], m[8], 0, 0, 0, 0, 1);
	}

	/** The values of the camera face in a program that is bound. */
	public static final class Values {
		private final int[] matrixAt = new int[MATRICES.length];
		private final Matrix4f[] matrices = new Matrix4f[MATRICES.length];
		private final int[] inverseAt = new int[INVERSES.length];
		private final Matrix4f[] inverses = new Matrix4f[INVERSES.length];
		private final int faceTurnAt;
		private final int regionAt;
		private final int dhCameraAt;
		private final int[] positionAt = new int[POSITIONS.length];
		private final float[][] positions = new float[POSITIONS.length][3];
		private final float[] floats = new float[16];

		public Values(int program) {
			for (int i = 0; i < MATRICES.length; i++) {
				this.matrixAt[i] = GL20.glGetUniformLocation(program, MATRICES[i]);
				this.matrices[i] = this.readMatrix(program, this.matrixAt[i]);
			}
			for (int i = 0; i < INVERSES.length; i++) {
				this.inverseAt[i] = GL20.glGetUniformLocation(program, INVERSES[i]);
				this.inverses[i] = this.readMatrix(program, this.inverseAt[i]);
			}
			// The patched pack lays out its voxel volumes in the frame of the camera face with it. Iris keeps it at the identity.
			this.faceTurnAt = GL20.glGetUniformLocation(program, "cubism_faceTurn4");
			this.regionAt = GL20.glGetUniformLocation(program, "cubism_dhRegion");
			this.dhCameraAt = GL20.glGetUniformLocation(program, "cubism_dhCamera");
			for (int i = 0; i < POSITIONS.length; i++) {
				this.positionAt[i] = GL20.glGetUniformLocation(program, POSITIONS[i]);
				if (this.positionAt[i] >= 0) {
					GL20.glGetUniformfv(program, this.positionAt[i], this.positions[i]);
				}
			}
		}

		private @Nullable Matrix4f readMatrix(int program, int location) {
			if (location < 0) {
				return null;
			}
			GL20.glGetUniformfv(program, location, this.floats);
			return new Matrix4f().set(this.floats);
		}

		/** Writes the values of the face that draws into the program, which must be bound. */
		public void apply() {
			int[] m = motion;
			if (m == null) {
				return;
			}
			// Columns of the turn are the columns of R, the same turn that folds the face into the camera face.
			Matrix4f turn = turn(m);
			for (int i = 0; i < MATRICES.length; i++) {
				if (this.matrices[i] != null) {
					this.writeMatrix(this.matrixAt[i], new Matrix4f(this.matrices[i]).mul(turn));
				}
			}
			for (int i = 0; i < INVERSES.length; i++) {
				if (this.inverses[i] != null) {
					this.writeMatrix(this.inverseAt[i], new Matrix4f(turn).transpose().mul(this.inverses[i]));
				}
			}
			if (this.faceTurnAt >= 0) {
				this.writeMatrix(this.faceTurnAt, turn);
			}
			if (this.regionAt >= 0) {
				GL20.glUniform4f(this.regionAt, region[0], region[1], region[2], region[3]);
			}
			if (this.dhCameraAt >= 0) {
				GL20.glUniform4f(this.dhCameraAt, region[4], region[5], region[6], region[7]);
			}
			for (int i = 0; i < POSITIONS.length; i++) {
				if (this.positionAt[i] >= 0) {
					float[] p = this.positions[i];
					float x = p[0] - m[9], y = p[1] - m[10], z = p[2] - m[11];
					GL20.glUniform3f(this.positionAt[i],
						m[0] * x + m[3] * y + m[6] * z, m[1] * x + m[4] * y + m[7] * z, m[2] * x + m[5] * y + m[8] * z);
				}
			}
		}

		private void writeMatrix(int location, Matrix4f value) {
			GL20.glUniformMatrix4fv(location, false, value.get(this.floats));
		}
	}
}

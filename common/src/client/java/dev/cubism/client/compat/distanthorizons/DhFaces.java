package dev.cubism.client.compat.distanthorizons;

import com.mojang.logging.LogUtils;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import com.seibel.distanthorizons.core.pos.DhSectionPos;
import com.seibel.distanthorizons.core.pos.blockPos.DhBlockPos2D;
import com.seibel.distanthorizons.core.render.RenderParam;
import com.seibel.distanthorizons.core.util.math.DhVec3d;
import dev.cubism.client.SeamClient;
import dev.cubism.client.compat.iris.IrisFaceUniforms;
import dev.cubism.client.compat.iris.IrisLink;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.compat.distanthorizons.DhCube;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.joml.FrustumIntersection;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * Distant Horizons on the cube. DH draws its LODs where they lie in storage, where the face regions sit side by side.
 * Like the folded faces of Sodium, the LODs of each face draw from the position that the camera would have in that
 * face, with the turn that carries the face to the camera face. A LOD section can be wider than the gap between two
 * faces, so a face draws every section that reaches into its region, and the terrain shader drops what lies outside it.
 * Only load this class when DH is present.
 */
public final class DhFaces {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int FACES = SeamLayout.FACES.length;
	private static final float FAR = 1.0E30F;
	/** The region of the face that draws, in storage X and Z relative to the camera in that face: min X, max X, min Z, max Z. */
	private static final float[] REGION = {-FAR, FAR, -FAR, FAR};
	/**
	 * How the face that draws drops the blocks past its wedge: 1 where it loses the blocks on the diagonal along its X,
	 * then along its Z, to the face across (the faces share them in the order Y, X, Z, see SeamLayout.ownerFace), then
	 * whether it drops any.
	 */
	private static final float[] WEDGE = new float[3];
	/** The folded camera relative to the center of the face that draws, and the width of the light blend at its edges. */
	private static final float[] CAMERA = {0, 0, 0, 1};
	/** The camera of the last frame, in storage, for the thread that picks the detail of the LODs. */
	private static volatile double cameraX = Double.NaN, cameraY, cameraZ;
	/** The face that draws now, or -1. */
	private static int face = -1;
	/** Whether another face drew before this one in the same pass. */
	private static boolean laterFace;
	/** The buffers of each face that the last frame drew, for the scripted client run. */
	private static final int[] DRAWN = new int[FACES];

	private DhFaces() {
	}

	/** Draws the buffers once per face, each face with its own camera and matrix. */
	public static void draw(SeamLayout layout, RenderParam param, IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> buffers,
			Consumer<IDhApiReadOnlyList<IDhApiTerrainBufferContainer>> drawFace) {
		DhVec3d camera = param.exactCameraPosition;
		cameraY = camera.y;
		cameraZ = camera.z;
		cameraX = camera.x;
		DhApiMat4f matrix = param.dhMvmProjMatrix;
		DhApiMat4f original = new DhApiMat4f(matrix);
		Matrix4f base = toJoml(original);
		int primary = layout.regionOfX((int) Math.floor(camera.x));
		int half = layout.spacing / 2;
		int bottom = param.worldYOffset, top = bottom + param.clientLevelWrapper.getMaxHeight();
		// The matrix of DH is that of the player camera, also while Iris draws the shadows from the sun.
		boolean shadows = SeamClient.IRIS && IrisLink.shadowsActive();
		try {
			for (int f = 0; f < FACES; f++) {
				int[] m = layout.motion(f, primary);
				// The camera as it stands in face f: the inverse of the motion that carries the face to the camera face.
				double cx = camera.x - m[9], cy = camera.y - m[10], cz = camera.z - m[11];
				DhVec3d folded = new DhVec3d(
					m[0] * cx + m[3] * cy + m[6] * cz,
					m[1] * cx + m[4] * cy + m[7] * cz,
					m[2] * cx + m[5] * cy + m[8] * cz);
				Matrix4f turned = new Matrix4f(base).mul(new Matrix4f(m[0], m[3], m[6], 0, m[1], m[4], m[7], 0, m[2], m[5], m[8], 0, 0, 0, 0, 1));
				List<IDhApiTerrainBufferContainer> list = inView(layout, f, buffers, shadows ? null : new FrustumIntersection(turned), folded, bottom, top);
				DRAWN[f] = list.size();
				if (list.isEmpty()) {
					continue;
				}
				param.exactCameraPosition = folded;
				fromJoml(turned, matrix);
				REGION[0] = (float) (layout.offsetX(f) - half - folded.x);
				REGION[1] = (float) (layout.offsetX(f) + half - folded.x);
				REGION[2] = (float) (-half - folded.z);
				REGION[3] = (float) (half - folded.z);
				CAMERA[0] = (float) (folded.x - layout.offsetX(f));
				CAMERA[1] = (float) (folded.y - layout.centerY);
				CAMERA[2] = (float) folded.z;
				CAMERA[3] = (float) CubeTime.EDGE_BLEND;
				WEDGE[0] = losesTie(layout, f, 1, 0);
				WEDGE[1] = losesTie(layout, f, 0, 1);
				WEDGE[2] = 1.0F;
				face = f;
				if (SeamClient.IRIS) {
					// The terrain programs of a shader pack take the frame from the pack uniforms, as the folded faces of Sodium do.
					// They drop the blocks past the wedge by one number for both axes, see IrisDhRegionMixin.
					IrisFaceUniforms.beginFace(m, new float[] {
						REGION[0], REGION[1], REGION[2], REGION[3], CAMERA[0], CAMERA[1], CAMERA[2], WEDGE[0] + 2.0F * WEDGE[1]
					});
				}
				drawFace.accept(new IDhApiReadOnlyList<>() {
					@Override
					public IDhApiTerrainBufferContainer get(int index) {
						return list.get(index);
					}

					@Override
					public int size() {
						return list.size();
					}
				});
				laterFace = true;
			}
		} finally {
			face = -1;
			laterFace = false;
			if (SeamClient.IRIS) {
				IrisFaceUniforms.endFaces();
			}
			REGION[0] = REGION[2] = -FAR;
			REGION[1] = REGION[3] = FAR;
			WEDGE[2] = 0.0F;
			param.exactCameraPosition = camera;
			fromJoml(base, matrix);
		}
	}

	/** The buffers that reach into the region of a face and can show on the screen, the nearest in storage first as DH gives them. */
	private static List<IDhApiTerrainBufferContainer> inView(SeamLayout layout, int f, IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> buffers,
			@Nullable FrustumIntersection frustum, DhVec3d camera, int bottom, int top) {
		List<IDhApiTerrainBufferContainer> list = new ArrayList<>();
		int half = layout.spacing / 2, regionMin = layout.offsetX(f) - half, regionMax = regionMin + layout.spacing;
		for (int i = 0; i < buffers.size(); i++) {
			IDhApiTerrainBufferContainer buffer = buffers.get(i);
			var corner = buffer.getMinCornerBlockPos();
			// The detail of a buffer is its block detail: a column is 2^detail blocks wide, and the buffer 64 columns.
			int width = 1 << buffer.getDetailLevel() + DhSectionPos.SECTION_BLOCK_DETAIL_LEVEL;
			int minX = Math.max(corner.x, regionMin), maxX = Math.min(corner.x + width, regionMax);
			int minZ = Math.max(corner.z, -half), maxZ = Math.min(corner.z + width, half);
			if (minX < maxX && minZ < maxZ && (frustum == null || frustum.testAab(
					(float) (minX - camera.x), (float) (bottom - camera.y), (float) (minZ - camera.z),
					(float) (maxX - camera.x), (float) (top - camera.y), (float) (maxZ - camera.z)))) {
				list.add(buffer);
			}
		}
		return list;
	}

	/**
	 * The distance on the cube from the camera to the LOD column {@code x z}: the column, at the surface of its face, turned
	 * into the camera face. NaN before the first frame and outside the faces.
	 */
	public static double distance(SeamLayout layout, int x, int z) {
		double camX = cameraX;
		return Double.isNaN(camX) ? Double.NaN : DhCube.distance(layout, camX, cameraY, cameraZ, x, z);
	}

	/** The camera of the last frame, to hold one position through a sort. Null before the first frame. */
	public static double @Nullable [] camera() {
		double camX = cameraX;
		return Double.isNaN(camX) ? null : new double[] {camX, cameraY, cameraZ};
	}

	/**
	 * The center of the LOD tree: the middle of the row of faces when the tree is wide enough to hold the row or the camera
	 * is in space, which lies far from the row in storage, else {@code pos}.
	 */
	public static DhBlockPos2D treeCenter(SeamLayout layout, DhBlockPos2D pos, int diameter) {
		int first = layout.offsetX(0), last = layout.offsetX(FACES - 1);
		boolean wide = diameter >= last - first + layout.spacing;
		return wide || layout.regionOfX(pos.x) == SeamLayout.SPACE ? new DhBlockPos2D((first + last) / 2, 0) : pos;
	}

	public static int face() {
		return face;
	}

	public static boolean laterFace() {
		return laterFace;
	}

	public static float[] region() {
		return REGION;
	}

	public static float[] wedge() {
		return WEDGE;
	}

	public static float[] cameraInFace() {
		return CAMERA;
	}

	/** For the scripted client run. */
	public static String describe() {
		StringBuilder drawn = new StringBuilder("lods");
		for (int f = 0; f < FACES; f++) {
			drawn.append(' ').append(SeamLayout.FACES[f].getName()).append('=').append(DRAWN[f]);
		}
		return drawn.toString();
	}

	/** 1 when face {@code f} loses the blocks on its diagonal along local axis {@code (dx, 0, dz)}, else 0. */
	private static float losesTie(SeamLayout layout, int f, int dx, int dz) {
		int[] origin = new int[3], step = new int[3], up = new int[3];
		layout.toCube(f, layout.offsetX(f), layout.centerY, 0, origin);
		layout.toCube(f, layout.offsetX(f) + dx, layout.centerY, dz, step);
		layout.toCube(f, layout.offsetX(f), layout.centerY + 1, 0, up);
		return tieOrder(step, origin) < tieOrder(up, origin) ? 1.0F : 0.0F;
	}

	/** The place of the cube axis from {@code origin} to {@code to} in the order Y, X, Z. */
	private static int tieOrder(int[] to, int[] origin) {
		return to[1] != origin[1] ? 0 : to[0] != origin[0] ? 1 : 2;
	}

	/**
	 * Clips the terrain of DH to the region of the face that draws. The vertex shader passes the storage X and Z of each
	 * vertex relative to the camera, before the curvature of DH bends them, and the fragment shader drops the pixels
	 * outside the region. Outside the cube the region holds everything.
	 */
	public static String patchShader(String path, String source) {
		if (path.endsWith("/terrain/gl/vert.vert")) {
			source = replaceOnce(path, source, "uniform sampler2D uLightMap;", """
				uniform sampler2D uLightMap;
				uniform vec4 cubismCamera;
				uniform int cubismFace;
				out vec2 vCubismXZ;
				out vec3 vCubismVoxel;
				// The normal index of DH, in the order of EDhDirection.
				const vec3 CUBISM_NORMALS[6] = vec3[6](vec3(0.0, -1.0, 0.0), vec3(0.0, 1.0, 0.0), vec3(0.0, 0.0, -1.0), vec3(0.0, 0.0, 1.0), vec3(-1.0, 0.0, 0.0), vec3(1.0, 0.0, 0.0));
				""" + FaceLightmaps.SHADER_FUNCTION);
			source = replaceOnce(path, source, "    // apply the earth curvature if needed", """
				    vCubismXZ = vertexWorldPos.xz;
				    vec3 cubismPosition = vertexWorldPos;
				    vCubismVoxel = cubismCamera.xyz + vertexWorldPos - 0.5 * CUBISM_NORMALS[min(vNormalIndex, 5u)];

				    // apply the earth curvature if needed""");
			return replaceOnce(path, source, "texture(uLightMap, vec2(skyLight, blockLight))",
				"cubism_light(uLightMap, vec2(skyLight, blockLight), cubismPosition, cubismFace, cubismCamera)");
		}
		if (path.endsWith("/terrain/gl/frag.frag")) {
			source = replaceOnce(path, source, "out vec4 fragColor;", """
				out vec4 fragColor;
				in vec2 vCubismXZ;
				in vec3 vCubismVoxel;
				uniform vec4 cubismRegion;
				uniform vec3 cubismWedge;""");
			return replaceOnce(path, source, "void main()\n{", """
				void main()
				{
				    if (vCubismXZ.x < cubismRegion.x || vCubismXZ.x >= cubismRegion.y || vCubismXZ.y < cubismRegion.z || vCubismXZ.y >= cubismRegion.w)
				    {
				        discard;
				    }
				    // The LODs hold blocks past the wedge of the face, see LodDataBuilderMixin. The block behind each face of the
				    // mesh tells whether it is one of them: the face of a block past the diagonal drops.
				    ivec3 cubismVoxel = ivec3(floor(vCubismVoxel));
				    if (cubismWedge.z > 0.5
				        && (cubismVoxel.y - abs(cubismVoxel.x) < int(cubismWedge.x) || cubismVoxel.y - abs(cubismVoxel.z) < int(cubismWedge.y)))
				    {
				        discard;
				    }""");
		}
		if (path.endsWith("/fade/gl/vanilla_fade.frag")) {
			source = replaceOnce(path, source, "uniform bool uDepthIsZeroToPositiveOne;", "uniform bool uDepthIsZeroToPositiveOne;\nuniform bool cubismCube;");
			// The fade takes every vanilla pixel far off as terrain at the end of the render distance and paints the LOD
			// behind it over it. On the cube the clouds of the next faces hang below the horizon, in front of the folded
			// LODs of those faces, so they were painted over. A vanilla pixel far in front of the LOD behind it stays. So does
			// one with no LOD behind it, where DH has either end of the depth: the fade put the sky there, and from high up
			// the ground was gone until its LODs came.
			return replaceOnce(path, source, "    else if (isGround)\n    {", """
				    else if (isGround && cubismCube && (dhFragmentDepth <= 0.0 || dhFragmentDepth >= 1.0
				        || length(dhVertexWorldPos) > 1.25 * length(calcViewPosition(mcFragmentDepth, uMcInvMvmProj)) + 32.0))
				    {
				        fragColor = vec4(combinedMcDhColor.rgb, 0.0);
				    }
				    else if (isGround)
				    {""");
		}
		return source;
	}

	private static String replaceOnce(String path, String source, String target, String replacement) {
		int at = source.indexOf(target);
		if (at < 0 || source.indexOf(target, at + 1) >= 0) {
			LOGGER.warn("Cubism could not patch the Distant Horizons shader {}: the faces may draw over each other", path);
			return source;
		}
		return source.substring(0, at) + replacement + source.substring(at + target.length());
	}

	/** DH names the fields of its matrix by row, then column. */
	private static Matrix4f toJoml(DhApiMat4f d) {
		return new Matrix4f(
			d.m00, d.m10, d.m20, d.m30,
			d.m01, d.m11, d.m21, d.m31,
			d.m02, d.m12, d.m22, d.m32,
			d.m03, d.m13, d.m23, d.m33);
	}

	private static void fromJoml(Matrix4f j, DhApiMat4f d) {
		d.m00 = j.m00(); d.m01 = j.m10(); d.m02 = j.m20(); d.m03 = j.m30();
		d.m10 = j.m01(); d.m11 = j.m11(); d.m12 = j.m21(); d.m13 = j.m31();
		d.m20 = j.m02(); d.m21 = j.m12(); d.m22 = j.m22(); d.m23 = j.m32();
		d.m30 = j.m03(); d.m31 = j.m13(); d.m32 = j.m23(); d.m33 = j.m33();
	}
}

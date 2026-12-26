package dev.cubism.neoforge.clientmixin;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.cubism.border.SurfaceBorder;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.Util;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the world border of a cube over its surface: the lines of each face (see SurfaceBorder.faceLines) as walls that
 * stand up from that face, and the parts that run down the slopes between faces (see SurfaceBorder.slopePieces). The
 * walls of other faces move into view with the same motion as their terrain.
 */
@Mixin(LevelRenderer.class)
public abstract class WorldBorderLevelRendererMixin {
	/** How high the walls reach above the center of the cube, past the radius: well above the sky of a face. */
	@Unique
	private static final double CUBISM$ABOVE = 448.0;
	/** How far from a slope it starts to show. */
	@Unique
	private static final double CUBISM$SLOPE_FADE = 32.0;

	@Shadow
	@Final
	private static ResourceLocation FORCEFIELD_LOCATION;
	@Shadow
	private @Nullable ClientLevel level;

	@Inject(method = "renderWorldBorder", at = @At("HEAD"), cancellable = true)
	private void cubism$drawWalls(Camera camera, CallbackInfo ci) {
		WorldBorder border = this.level.getWorldBorder();
		SurfaceBorder.Wrap wrap = SurfaceBorder.wrap(border);
		if (wrap == null) {
			// A border wider than the whole cube has no wall.
			if (SurfaceBorder.beyond(border)) {
				ci.cancel();
			}
			return;
		}
		ci.cancel();
		SeamLayout layout = wrap.layout();
		Vec3 cameraPos = camera.getPosition();
		double renderDistance = Minecraft.getInstance().options.getEffectiveRenderDistance() * 16;
		List<double[][]> walls = new ArrayList<>();
		int cameraFace = SeamInteraction.regionFace(layout, cameraPos.x, cameraPos.z);
		double slope = Double.MAX_VALUE;
		if (cameraFace >= 0 && cameraFace < SeamLayout.FACES.length) {
			double top = layout.radius + CUBISM$ABOVE;
			for (int face = 0; face < SeamLayout.FACES.length; face++) {
				int[] motion = face == cameraFace ? null : layout.motion(face, cameraFace);
				for (double[] line : SurfaceBorder.faceLines(layout.radius, wrap.center(), wrap.half(), face, top)) {
					cubism$addWall(walls, layout, face, motion, line, top, cameraPos, renderDistance);
				}
				for (int neighbor = face + 1; neighbor < SeamLayout.FACES.length; neighbor++) {
					for (SurfaceBorder.SlopePiece piece : SurfaceBorder.slopePieces(layout.radius, wrap.center(), wrap.half(), face, neighbor)) {
						slope = Math.min(slope, cubism$addSlope(walls, layout, face, motion, piece, cameraPos, renderDistance));
					}
				}
			}
		}
		// The walls fade in as vanilla, by the distance from the column of the camera to the line of the border. The slopes
		// lie under the surface, often nearer than the walls, so they fade in over a shorter range of their own.
		double distance = border.getDistanceToBorder(cameraPos.x, cameraPos.z);
		double alpha = Math.max(cubism$fade(distance, renderDistance), cubism$fade(slope, Math.min(renderDistance, CUBISM$SLOPE_FADE)));
		if (!walls.isEmpty() && alpha > 0.0) {
			cubism$draw(walls, cameraPos, border.getStatus().getColor(), (float) alpha);
		}
	}

	/** The render state of vanilla's border, with its scrolling texture. */
	@Unique
	private static void cubism$draw(List<double[][]> walls, Vec3 camera, int color, float alpha) {
		RenderSystem.enableBlend();
		RenderSystem.enableDepthTest();
		RenderSystem.blendFuncSeparate(
			GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE, GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO
		);
		RenderSystem.setShaderTexture(0, FORCEFIELD_LOCATION);
		RenderSystem.depthMask(Minecraft.useShaderTransparency());
		RenderSystem.setShaderColor((color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, alpha);
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		RenderSystem.polygonOffset(-3.0F, -3.0F);
		RenderSystem.enablePolygonOffset();
		RenderSystem.disableCull();
		float scroll = (Util.getMillis() % 3000L) / 3000.0F;
		BufferBuilder builder = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		for (double[][] wall : walls) {
			for (double[] c : wall) {
				builder.addVertex((float) (c[0] - camera.x), (float) (c[1] - camera.y), (float) (c[2] - camera.z))
					.setUv(scroll + (float) c[3], scroll + (float) c[4]);
			}
		}
		MeshData mesh = builder.build();
		if (mesh != null) {
			BufferUploader.drawWithShader(mesh);
		}
		RenderSystem.enableCull();
		RenderSystem.polygonOffset(0.0F, 0.0F);
		RenderSystem.disablePolygonOffset();
		RenderSystem.disableBlend();
		RenderSystem.defaultBlendFunc();
		RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
		RenderSystem.depthMask(true);
	}

	/**
	 * The wall of one line of a face, from the diagonals of the wedge of the face up to {@code top} above the center of
	 * the cube. Below the diagonals the space belongs to the next face, so the bottom of the wall bends at the two
	 * points where the line meets them.
	 */
	@Unique
	private static void cubism$addWall(
		List<double[][]> walls, SeamLayout layout, int face, int[] motion, double[] line, double top, Vec3 camera, double reach
	) {
		boolean alongV = line[0] == line[2];
		double at = alongV ? line[0] : line[1];
		double from = alongV ? line[1] : line[0];
		double to = alongV ? line[3] : line[2];
		// As in vanilla, the texture runs to the left of a viewer inside who faces the wall, so that its stripes move
		// the same way around the whole border.
		double flow = alongV ? -line[4] : line[4];
		double base = 2.0 * Math.floor(Math.min(from * flow, to * flow) / 2.0);
		double[] cuts = {from, -Math.abs(at), Math.abs(at), to};
		double last = from;
		for (int i = 1; i < cuts.length; i++) {
			double next = i == cuts.length - 1 ? to : Mth.clamp(cuts[i], last, to);
			if (next <= last) {
				continue;
			}
			double[][] corners = new double[4][];
			corners[0] = cubism$corner(layout, face, motion, alongV, at, last, Math.max(Math.abs(at), Math.abs(last)), flow, base);
			corners[1] = cubism$corner(layout, face, motion, alongV, at, next, Math.max(Math.abs(at), Math.abs(next)), flow, base);
			corners[2] = cubism$corner(layout, face, motion, alongV, at, next, top, flow, base);
			corners[3] = cubism$corner(layout, face, motion, alongV, at, last, top, flow, base);
			last = next;
			cubism$addIfNear(walls, corners, camera, reach);
		}
	}

	/**
	 * A part of the wall that runs down the slope between two faces, cut into quads. A three-sided part repeats its
	 * last corner. The texture keeps its squares on the slope, which is longer than its depth by the root of two.
	 */
	@Unique
	private static double cubism$addSlope(
		List<double[][]> walls, SeamLayout layout, int face, int[] motion, SurfaceBorder.SlopePiece piece, Vec3 camera, double reach
	) {
		double flow = piece.alongV() ? -piece.out() : piece.out();
		double base = Double.MAX_VALUE;
		for (double[] c : piece.corners()) {
			base = Math.min(base, c[3] * flow);
		}
		base = 2.0 * Math.floor(base / 2.0);
		double[][] points = new double[piece.corners().length][];
		for (int k = 0; k < points.length; k++) {
			double[] c = piece.corners()[k];
			Vec3 p = new Vec3(layout.offsetX(face) + 0.5 + c[0], layout.centerY + 0.5 + c[1], 0.5 + c[2]);
			if (motion != null) {
				p = SeamInteraction.move(motion, p);
			}
			points[k] = new double[] {p.x, p.y, p.z, (c[3] * flow - base) / 2.0, -c[4] * Math.sqrt(2.0) / 2.0};
		}
		double nearest = Double.MAX_VALUE;
		for (int k = 1; k + 1 < points.length; k += 2) {
			double[] last = k + 2 < points.length ? points[k + 2] : points[k + 1];
			double[][] quad = {points[0], points[k], points[k + 1], last};
			if (cubism$addIfNear(walls, quad, camera, reach)) {
				nearest = Math.min(nearest, Math.min(cubism$toTriangle(camera, quad[0], quad[1], quad[2]), cubism$toTriangle(camera, quad[0], quad[2], quad[3])));
			}
		}
		return nearest;
	}

	/** Vanilla's fade: none past the range, full at the border. */
	@Unique
	private static double cubism$fade(double distance, double range) {
		return distance >= range ? 0.0 : Mth.clamp(Math.pow(1.0 - distance / range, 4.0), 0.0, 1.0);
	}

	/** The distance from a point to a triangle, from its closest point (Ericson, Real-Time Collision Detection 5.1.5). */
	@Unique
	private static double cubism$toTriangle(Vec3 p, double[] a, double[] b, double[] c) {
		Vec3 va = new Vec3(a[0], a[1], a[2]);
		Vec3 ab = new Vec3(b[0], b[1], b[2]).subtract(va);
		Vec3 ac = new Vec3(c[0], c[1], c[2]).subtract(va);
		Vec3 ap = p.subtract(va);
		double d1 = ab.dot(ap);
		double d2 = ac.dot(ap);
		if (d1 <= 0.0 && d2 <= 0.0) {
			return ap.length();
		}
		Vec3 bp = p.subtract(va.add(ab));
		double d3 = ab.dot(bp);
		double d4 = ac.dot(bp);
		if (d3 >= 0.0 && d4 <= d3) {
			return bp.length();
		}
		double vc = d1 * d4 - d3 * d2;
		if (vc <= 0.0 && d1 >= 0.0 && d3 <= 0.0) {
			double v = d1 / (d1 - d3);
			return ap.subtract(ab.scale(v)).length();
		}
		Vec3 cp = p.subtract(va.add(ac));
		double d5 = ab.dot(cp);
		double d6 = ac.dot(cp);
		if (d6 >= 0.0 && d5 <= d6) {
			return cp.length();
		}
		double vb = d5 * d2 - d1 * d6;
		if (vb <= 0.0 && d2 >= 0.0 && d6 <= 0.0) {
			double w = d2 / (d2 - d6);
			return ap.subtract(ac.scale(w)).length();
		}
		double va2 = d3 * d6 - d5 * d4;
		if (va2 <= 0.0 && d4 - d3 >= 0.0 && d5 - d6 >= 0.0) {
			double w = (d4 - d3) / (d4 - d3 + (d5 - d6));
			return bp.subtract(ac.subtract(ab).scale(w)).length();
		}
		double sum = va2 + vb + vc;
		if (Math.abs(sum) < 1.0E-12) {
			// A side of no length, as the repeated corner of a three-sided part.
			return Math.min(ap.length(), Math.min(bp.length(), cp.length()));
		}
		double v = vb / sum;
		double w = vc / sum;
		return ap.subtract(ab.scale(v)).subtract(ac.scale(w)).length();
	}

	@Unique
	private static boolean cubism$addIfNear(List<double[][]> walls, double[][] corners, Vec3 camera, double reach) {
		double minX = Double.MAX_VALUE;
		double minY = Double.MAX_VALUE;
		double minZ = Double.MAX_VALUE;
		double maxX = -Double.MAX_VALUE;
		double maxY = -Double.MAX_VALUE;
		double maxZ = -Double.MAX_VALUE;
		for (double[] c : corners) {
			minX = Math.min(minX, c[0]);
			minY = Math.min(minY, c[1]);
			minZ = Math.min(minZ, c[2]);
			maxX = Math.max(maxX, c[0]);
			maxY = Math.max(maxY, c[1]);
			maxZ = Math.max(maxZ, c[2]);
		}
		double dx = Math.max(Math.max(minX - camera.x, camera.x - maxX), 0.0);
		double dy = Math.max(Math.max(minY - camera.y, camera.y - maxY), 0.0);
		double dz = Math.max(Math.max(minZ - camera.z, camera.z - maxZ), 0.0);
		if (dx * dx + dy * dy + dz * dz < reach * reach) {
			walls.add(corners);
			return true;
		}
		return false;
	}

	/** A corner of a wall: a point of a line of a face at a height above the center of the cube, in the camera frame. */
	@Unique
	private static double[] cubism$corner(
		SeamLayout layout, int face, int[] motion, boolean alongV, double at, double s, double height, double flow, double base
	) {
		double u = alongV ? at : s;
		double v = alongV ? s : at;
		Vec3 p = new Vec3(layout.offsetX(face) + 0.5 + u, layout.centerY + 0.5 + height, 0.5 + v);
		if (motion != null) {
			p = SeamInteraction.move(motion, p);
		}
		return new double[] {p.x, p.y, p.z, (s * flow - base) / 2.0, -height / 2.0};
	}
}

package dev.cubism.client.render;

import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.time.CubeTime;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Shades block faces near an edge by their direction to a rounded surface over the edge, not to the face. Vanilla shades
 * each face by its direction in its own face frame, so near the diagonal a top face of one face sits in the same plane as
 * a side face of the next, and the two get different shades. Here the frame of the shade turns over the edge, and the
 * two side shades meet at their mean on the diagonal, where the two faces then agree. On the flat part of a face the
 * shade is the one of vanilla.
 *
 * <p>Vanilla 1.21.1 asks the level for the shade of one direction, so the table of a block is made for its position and
 * read once. The experimental light pipeline of NeoForge, off by default, asks by the normal of each vertex instead.
 */
public final class CubeShade {
	private CubeShade() {}

	/** The shades of the six directions. */
	private record CardinalLighting(float down, float up, float north, float south, float west, float east) {}

	/** The shade of one direction for the block at a position, where vanilla gives {@code shade}. */
	public static float at(BlockAndTintGetter level, BlockPos pos, Direction direction, float shade) {
		return at(SeamClient.layout, level, pos, direction, shade);
	}

	static float at(@Nullable SeamLayout layout, BlockAndTintGetter level, BlockPos pos, Direction direction, float shade) {
		Surface surface = surface(layout, level, pos);
		return surface == null ? shade : surface.shade(direction.getStepX(), direction.getStepY(), direction.getStepZ());
	}

	/**
	 * The shade of a normal for the block at a position, where the light pipeline of NeoForge gives {@code shade}. Its
	 * shades between the six directions are not those of the table here, so the turn only scales them.
	 */
	public static float at(BlockAndTintGetter level, BlockPos pos, float x, float y, float z, float shade) {
		return at(SeamClient.layout, level, pos, x, y, z, shade);
	}

	static float at(@Nullable SeamLayout layout, BlockAndTintGetter level, BlockPos pos, float x, float y, float z, float shade) {
		Surface surface = surface(layout, level, pos);
		if (surface == null) {
			return shade;
		}
		float flat = surface.flat(x, y, z);
		// A face that leans with the surface would get more than the shade of up, and more than 1 spoils the vertex color.
		return flat <= 0.0F ? shade : Math.min(shade * surface.shade(x, y, z) / flat, Math.max(shade, surface.lighting.up()));
	}

	/** The turn of the shade at a block, or null where the shade is the one of vanilla. */
	private static @Nullable Surface surface(@Nullable SeamLayout layout, BlockAndTintGetter level, BlockPos pos) {
		if (layout == null) {
			return null;
		}
		// The shades of the top and the side of a block swap over the diagonal. Over the rounding of the terrain, as small
		// as 2 blocks, the swap was a line along the edge, so it spreads over the width where the light of the faces blends.
		double radius = Math.max(layout.edgeRounding(), CubeTime.EDGE_BLEND);
		Vec3 gravity = layout.gravity.airGravity(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, radius);
		if (gravity == null) {
			return null;
		}
		CardinalLighting lighting = new CardinalLighting(
			level.getShade(Direction.DOWN, true), level.getShade(Direction.UP, true), level.getShade(Direction.NORTH, true),
			level.getShade(Direction.SOUTH, true), level.getShade(Direction.WEST, true), level.getShade(Direction.EAST, true));
		Vector3f up = new Vector3f((float) -gravity.x, (float) -gravity.y, (float) -gravity.z);
		// Turns a normal into a frame whose up is the surface, the shortest way from the face frame.
		Quaternionf toSurface = new Quaternionf().rotationTo(0.0F, 1.0F, 0.0F, up.x, up.y, up.z).conjugate();
		// The tilt is 45 degrees on the diagonal of an edge and more toward a corner.
		float tilt = Mth.clamp((float) Math.acos(Mth.clamp(up.y, -1.0F, 1.0F)) / Mth.HALF_PI * 2.0F, 0.0F, 1.0F);
		float side = (lighting.east() + lighting.north()) / 2.0F;
		float sideX = Mth.lerp(tilt, lighting.east(), side);
		float sideZ = Mth.lerp(tilt, lighting.north(), side);
		// Over the diagonal the ground is a staircase whose faces all lean 45 degrees from the surface, which made it
		// darker than flat ground (0.85 for 1.0). The face that leans least takes the shade of up, as flat ground does.
		float brightest = 0.0F;
		for (Direction direction : Direction.values()) {
			brightest = Math.max(brightest, turned(lighting, toSurface, direction.getStepX(), direction.getStepY(), direction.getStepZ(), sideX, sideZ));
		}
		return new Surface(lighting, toSurface, sideX, sideZ, lighting.up() / brightest);
	}

	/** The shades over the surface at one block. */
	private record Surface(CardinalLighting lighting, Quaternionf toSurface, float sideX, float sideZ, float scale) {
		float shade(float x, float y, float z) {
			return this.scale * turned(this.lighting, this.toSurface, x, y, z, this.sideX, this.sideZ);
		}

		/** The shade of the same normal on the flat part of a face. */
		float flat(float x, float y, float z) {
			return blend(this.lighting, x, y, z, this.lighting.east(), this.lighting.north());
		}
	}

	private static float turned(CardinalLighting lighting, Quaternionf toSurface, float x, float y, float z, float sideX, float sideZ) {
		Vector3f normal = toSurface.transform(new Vector3f(x, y, z));
		return blend(lighting, normal.x, normal.y, normal.z, sideX, sideZ);
	}

	private static float blend(CardinalLighting lighting, float x, float y, float z, float sideX, float sideZ) {
		float above = Math.max(y, 0.0F);
		float below = Math.max(-y, 0.0F);
		return above * above * lighting.up() + below * below * lighting.down() + x * x * sideX + z * z * sideZ;
	}
}

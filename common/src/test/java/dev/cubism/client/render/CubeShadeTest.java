package dev.cubism.client.render;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndTintGetter;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The light pipeline of NeoForge asks for the shade by a normal, and must get the shades that the vanilla renderer gets. */
class CubeShadeTest {
	private static final BlockAndTintGetter LEVEL = (BlockAndTintGetter) Proxy.newProxyInstance(
		CubeShadeTest.class.getClassLoader(), new Class<?>[] {BlockAndTintGetter.class}, (level, method, args) -> vanilla((Direction) args[0]));

	private final SeamLayout layout = new SeamLayout(CubePlanetMath.TINY_DIAMETER_CHUNKS);

	private static float vanilla(Direction direction) {
		return switch (direction) {
			case DOWN -> 0.5F;
			case UP -> 1.0F;
			case NORTH, SOUTH -> 0.8F;
			case WEST, EAST -> 0.6F;
		};
	}

	private float ofNormal(BlockPos pos, Direction direction) {
		return CubeShade.at(this.layout, LEVEL, pos, direction.getStepX(), direction.getStepY(), direction.getStepZ(), vanilla(direction));
	}

	@Test
	void aNormalGetsTheShadeOfItsDirection() {
		int r = this.layout.radius;
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			for (int x = -r; x <= r; x += 7) {
				for (int z = -r; z <= r; z += 7) {
					BlockPos pos = new BlockPos(this.layout.offsetX(face) + x, this.layout.centerY + r, z);
					for (Direction direction : Direction.values()) {
						assertEquals(CubeShade.at(this.layout, LEVEL, pos, direction, vanilla(direction)), ofNormal(pos, direction), 1.0E-4F, () -> direction + " at " + pos);
					}
				}
			}
		}
	}

	@Test
	void theTopAndTheSideMeetInOneShade() {
		BlockPos edge = new BlockPos(this.layout.radius, this.layout.centerY + this.layout.radius, 0);
		assertEquals(ofNormal(edge, Direction.UP), ofNormal(edge, Direction.EAST), 0.02F);
		BlockPos middle = new BlockPos(0, this.layout.centerY + this.layout.radius, 0);
		assertEquals(vanilla(Direction.UP), ofNormal(middle, Direction.UP), 1.0E-4F);
		assertEquals(vanilla(Direction.EAST), ofNormal(middle, Direction.EAST), 1.0E-4F);
	}

	@Test
	void aSlantedFaceChangesWithoutAStep() {
		float half = (float) Math.sqrt(0.5);
		float before = Float.NaN;
		for (int x = 0; x <= this.layout.radius; x++) {
			float shade = CubeShade.at(this.layout, LEVEL, new BlockPos(x, this.layout.centerY + this.layout.radius, 0), half, half, 0.0F, 0.77F);
			assertTrue(shade > 0.5F && shade <= 1.0F, "shade " + shade + " at " + x);
			if (x > 0) {
				assertEquals(before, shade, 0.05F, "a step at " + x);
			}
			before = shade;
		}
	}
}

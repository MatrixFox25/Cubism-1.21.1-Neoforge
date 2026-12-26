package dev.cubism.neoforge.test;

import dev.cubism.border.SurfaceBorder;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * The world border over the surface of a Tiny cube, centered on the up face. A column past an edge lies farther from the
 * center by its depth below that edge.
 */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class BorderTests {
	private static int up() {
		int up = 0;
		while (SeamLayout.FACES[up] != Direction.UP) {
			up++;
		}
		return up;
	}

	/** The storage position over the east face, {@code depth} blocks below its edge with the up face. */
	private static BlockPos east(SeamLayout layout, int depth) {
		int x = layout.offsetX(up()) + layout.radius + 40;
		return SeamInteraction.owner(layout, new BlockPos(x, layout.centerY + layout.radius - depth, 0));
	}

	private static WorldBorder border(SeamLayout layout, double size) {
		WorldBorder border = new WorldBorder();
		((SurfaceBorder.Holder) border).cubism$setLayout(layout);
		border.setCenter(layout.offsetX(up()) + 0.5, 0.5);
		border.setSize(size);
		return border;
	}

	@GameTest(template = "empty")
	public static void borderMeasuresOverTheSurface(GameTestHelper helper) {
		SeamLayout layout = SeamLayout.of(helper.getLevel());
		helper.assertTrue(layout != null, "the test world is not a cube");
		int x = layout.offsetX(up());

		WorldBorder small = border(layout, 200);
		helper.assertTrue(small.isWithinBounds(new BlockPos(x + 98, 64, 0)), "98 blocks out is inside a half of 100");
		helper.assertTrue(!small.isWithinBounds(new BlockPos(x + 101, 64, 0)), "101 blocks out is outside a half of 100");
		helper.assertTrue(Math.abs(small.getDistanceToBorder(x + 90.5, 0.5) - 10) < 1e-6, "distance on the up face: " + small.getDistanceToBorder(x + 90.5, 0.5));
		helper.assertTrue(!small.isWithinBounds(east(layout, 20)), "the east face is outside a half of 100");
		BlockPos clamped = small.clampToBounds(x + 150.0, 64, 0);
		helper.assertTrue(small.isWithinBounds(clamped) && clamped.getX() > x + 90, "clamped to " + clamped);

		// The radius is 192, so a half of 300 reaches 108 blocks down the sides.
		WorldBorder large = border(layout, 600);
		helper.assertTrue(large.isWithinBounds(east(layout, 100)), "100 blocks down the east face is inside");
		helper.assertTrue(!large.isWithinBounds(east(layout, 120)), "120 blocks down the east face is outside");

		WorldBorder whole = border(layout, 59999968);
		helper.assertTrue(whole.isWithinBounds(east(layout, 150)) && whole.getDistanceToBorder(x, 0) == Double.MAX_VALUE,
			"a border wider than the cube has nothing near or outside it");
		helper.succeed();
	}

	/** Changes the border of the level and puts it back within one tick, so other tests never see it. */
	@GameTest(template = "empty")
	public static void borderStopsMovement(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		SeamLayout layout = SeamLayout.of(level);
		WorldBorder border = level.getWorldBorder();
		double size = border.getSize();
		double centerX = border.getCenterX();
		double centerZ = border.getCenterZ();
		int x = layout.offsetX(up());
		try {
			border.setCenter(x + 0.5, 0.5);
			border.setSize(200);
			level.getChunk((x + 98) >> 4, 0);
			Pig pig = new Pig(EntityType.PIG, level);
			pig.setPos(x + 98.5, 250, 0.5);
			pig.move(MoverType.SELF, new Vec3(5, 0, 0));
			double edge = x + 0.5 + 100;
			helper.assertTrue(pig.getBoundingBox().maxX <= edge + 1e-6 && pig.getX() > x + 98.5, "the pig stopped at " + (pig.getX() - x));

			border.setSize(600);
			// The pig stands a block inside the line, which lies 108 blocks down the east face.
			Vec3 at = Vec3.atCenterOf(east(layout, 107));
			level.getChunk(BlockPos.containing(at));
			pig.setPos(at);
			for (int depth : new int[] {106, 110}) {
				Vec3 spot = Vec3.atCenterOf(east(layout, depth));
				level.getChunk(BlockPos.containing(spot));
				boolean free = level.noCollision(pig, AABB.ofSize(spot, 0.5, 0.5, 0.5));
				helper.assertTrue(free == (depth < 108), depth + " blocks down the east face, free: " + free);
			}
		} finally {
			border.setSize(size);
			border.setCenter(centerX, centerZ);
		}
		helper.succeed();
	}
}

package dev.cubism.client.compat.xaeroworldmap.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import xaero.map.teleport.MapTeleporter;
import xaero.map.world.MapWorld;

/**
 * The map teleports to the storage position under the mouse, and the command reads cube coordinates, see
 * {@code WorldCoordinatesMixin}. Without this, only the top face was right.
 */
@Mixin(value = MapTeleporter.class, remap = false)
public abstract class MapTeleporterMixin {
	/** What the map passes for a place whose height it does not know. */
	@Unique private static final int UNKNOWN_HEIGHT = 32767;

	@WrapMethod(method = "teleport")
	private void cubism$teleportOnCube(Screen screen, MapWorld world, int x, int y, int z, @Nullable ResourceKey<Level> dimension, Operation<Void> original) {
		Minecraft minecraft = Minecraft.getInstance();
		SeamLayout layout = SeamLayout.ofClientLevel(dimension == null ? minecraft.level.dimension() : dimension);
		// The command would take an unknown height from the cube position of the player, a sideways axis on most faces.
		double height = y == UNKNOWN_HEIGHT ? Math.floor(minecraft.player.getY()) : y;
		Vec3 cube = layout == null ? null : layout.storageToCube(new Vec3(x + 0.5, height + 0.5, z + 0.5));
		if (cube == null) {
			original.call(screen, world, x, y, z, dimension);
			return;
		}
		BlockPos block = BlockPos.containing(cube);
		original.call(screen, world, block.getX(), block.getY(), block.getZ(), dimension);
	}
}

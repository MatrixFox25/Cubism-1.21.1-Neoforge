package dev.cubism.client.mixin.navigation;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** The targeted block and fluid lines of the F3 screen show cube coordinates, as the position lines do (see {@link DebugEntryPositionMixin}). */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugEntryLookingAtMixin {
	@Shadow private HitResult block;
	@Shadow private HitResult liquid;

	@ModifyReturnValue(method = "getSystemInformation", at = @At("RETURN"))
	private List<String> cubism$cubeTargets(List<String> lines) {
		lines.replaceAll(line -> line.contains("Targeted Block: ") ? cubism$cube(line, this.block)
			: line.contains("Targeted Fluid: ") ? cubism$cube(line, this.liquid) : line);
		return lines;
	}

	@Unique
	private static String cubism$cube(String line, HitResult hit) {
		SeamLayout layout = SeamClient.layout;
		if (layout == null || !(hit instanceof BlockHitResult target)) {
			return line;
		}
		BlockPos pos = target.getBlockPos();
		int face = SeamInteraction.regionFace(layout, pos.getX(), pos.getZ());
		if (face < 0) {
			return line;
		}
		int[] cube = new int[3];
		layout.toCube(face, pos.getX(), pos.getY(), pos.getZ(), cube);
		return line.substring(0, line.indexOf(": ") + 2) + cube[0] + ", " + (cube[1] - layout.centerY) + ", " + cube[2];
	}
}

package dev.cubism.mixin.border;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.border.SurfaceBorder;
import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.border.WorldBorder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A border keeps only its center and size, so it learns its cube from the level each time the level hands it out. */
@Mixin(Level.class)
public abstract class LevelBorderMixin {
	@ModifyReturnValue(method = "getWorldBorder", at = @At("RETURN"))
	private WorldBorder cubism$linkBorder(WorldBorder border) {
		((SurfaceBorder.Holder) border).cubism$setLayout(SeamLayout.of((Level) (Object) this));
		return border;
	}
}

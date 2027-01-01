package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.contraptions.OrientedContraptionEntity;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The body of a carriage turns about {@link CubeTracks#pivot} at an edge. For the drawing see CarriageBodyMixin. */
@Mixin(OrientedContraptionEntity.class)
public abstract class OrientedContraptionEntityMixin {
	@ModifyReturnValue(method = "getAnchorVec", at = @At("RETURN"))
	private Vec3 cubism$anchorOverEdge(Vec3 anchor) {
		return anchor.add(CubeTracks.pivot((OrientedContraptionEntity) (Object) this, 1.0F));
	}

	@ModifyReturnValue(method = "getPrevAnchorVec", at = @At("RETURN"))
	private Vec3 cubism$lastAnchorOverEdge(Vec3 anchor) {
		return anchor.add(CubeTracks.pivot((OrientedContraptionEntity) (Object) this, 0.0F));
	}
}

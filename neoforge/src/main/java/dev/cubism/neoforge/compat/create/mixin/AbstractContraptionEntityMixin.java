package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import dev.cubism.seam.CrossesItself;
import org.spongepowered.asm.mixin.Mixin;

/** A piston, bearing or track sets the place of its contraption each tick, and a crossing would pull it back and forth. */
@Mixin(AbstractContraptionEntity.class)
public abstract class AbstractContraptionEntityMixin implements CrossesItself {}

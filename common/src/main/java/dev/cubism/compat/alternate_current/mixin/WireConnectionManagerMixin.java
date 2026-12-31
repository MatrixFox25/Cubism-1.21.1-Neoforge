package dev.cubism.compat.alternate_current.mixin;

import alternate.current.wire.WireConnectionManager;
import alternate.current.wire.WireNode;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Dust gives power down a step only over a block that conducts, and takes it from there over any block. Across a seam
 * each of the two lies a step down from the other, so what one takes, the other gives.
 */
@Mixin(value = WireConnectionManager.class, remap = false)
public abstract class WireConnectionManagerMixin {
	@Shadow
	@Final
	WireNode owner;

	@WrapMethod(method = "add(Lalternate/current/wire/WireNode;IZZ)V")
	private void cubism$giveAcrossSeam(WireNode wire, int direction, boolean offer, boolean accept, Operation<Void> original) {
		original.call(wire, direction, offer || this.cubism$acrossSeam(((NodeAccessor) wire).cubism$pos()), accept);
	}

	@Unique
	private boolean cubism$acrossSeam(BlockPos pos) {
		SeamLayout layout = SeamLayout.of(((NodeAccessor) this.owner).cubism$level());
		return layout != null && SeamInteraction.blockMotion(layout, ((NodeAccessor) this.owner).cubism$pos(), pos) != null;
	}
}

package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.simibubi.create.content.logistics.depot.EjectorTargetHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** An ejector throws in the frame of its own face, so it aims at where a target of the next face shows there. */
@Mixin(EjectorTargetHandler.class)
public abstract class EjectorTargetHandlerMixin {
	@Shadow
	static BlockPos currentSelection;

	@WrapMethod(method = "flushSettings")
	private static void cubism$aimOverEdge(BlockPos ejector, Operation<Void> original) {
		cubism$shownFrom(ejector);
		original.call(ejector);
	}

	@WrapMethod(method = "drawArc")
	private static void cubism$drawOverEdge(Operation<Void> original) {
		BlockPos selected = currentSelection;
		if (Minecraft.getInstance().hitResult instanceof BlockHitResult hit) {
			cubism$shownFrom(hit.getBlockPos());
		}
		original.call();
		currentSelection = selected;
	}

	private static void cubism$shownFrom(BlockPos ejector) {
		if (currentSelection != null) {
			currentSelection = AcrossEdges.shown(Minecraft.getInstance().level, currentSelection, ejector);
		}
	}
}

package dev.cubism.neoforge.compat.tfmg.mixin;

import com.drmangotea.tfmg.content.electricity.connection.cables.CableConnection;
import com.drmangotea.tfmg.content.electricity.connection.cables.CablePos;
import com.drmangotea.tfmg.content.electricity.connection.cable_type.CableType;
import com.drmangotea.tfmg.content.machinery.misc.winding_machine.SpoolItem;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SpoolItem.class)
public abstract class SpoolItemMixin {
	/** Each connector keeps where the cable ends, for its length and to draw it. That is the place on its own face. The block itself is kept apart. */
	@WrapOperation(method = "useOn", at = @At(value = "NEW", target = "(Lcom/drmangotea/tfmg/content/electricity/connection/cables/CablePos;Lcom/drmangotea/tfmg/content/electricity/connection/cables/CablePos;Lnet/minecraft/core/BlockPos;Lcom/drmangotea/tfmg/content/electricity/connection/cable_type/CableType;Z)Lcom/drmangotea/tfmg/content/electricity/connection/cables/CableConnection;"))
	private CableConnection cubism$endAcrossEdge(CablePos start, CablePos end, BlockPos other, CableType type, boolean visible, Operation<CableConnection> original,
		@Local(argsOnly = true) UseOnContext context) {
		BlockPos shown = AcrossEdges.shown(context.getLevel(), BlockPos.containing(end), BlockPos.containing(start));
		return original.call(start, new CablePos(shown.getX(), shown.getY(), shown.getZ()), other, type, visible);
	}
}

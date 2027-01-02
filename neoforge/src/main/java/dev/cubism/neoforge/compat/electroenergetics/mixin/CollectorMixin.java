package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.railway_electrification.pantograph.PantographBlockEntity;
import com.george_vi.electroenergetics.content.railway_electrification.third_rail.RailContactShoeBlockEntity;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A pantograph or contact shoe looks for the wires in the frame of its own face. */
@Mixin({PantographBlockEntity.class, RailContactShoeBlockEntity.class})
public abstract class CollectorMixin {
	@WrapOperation(method = {"handleOnClient", "handleOnServer"}, at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;getPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$wireOnOwnFace(InWorldNode node, Level level, Operation<Vec3> original) {
		Vec3 pos = original.call(node, level);
		return pos == null ? null : AcrossEdges.shown(level, pos, Vec3.atCenterOf(((BlockEntity) (Object) this).getBlockPos()));
	}
}

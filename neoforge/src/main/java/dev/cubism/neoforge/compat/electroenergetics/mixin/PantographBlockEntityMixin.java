package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.railway_electrification.catenary.CatenaryConnection;
import com.george_vi.electroenergetics.content.railway_electrification.pantograph.PantographBlockEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PantographBlockEntity.class)
public abstract class PantographBlockEntityMixin {
	@WrapOperation(method = {"handleOnClient", "handleOnServer"}, at = {
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/content/railway_electrification/catenary/CatenaryConnection;getStartPos()Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/content/railway_electrification/catenary/CatenaryConnection;getEndingPos()Lnet/minecraft/world/phys/Vec3;")
	})
	private Vec3 cubism$catenaryOnOwnFace(CatenaryConnection catenary, Operation<Vec3> original) {
		BlockEntity self = (BlockEntity) (Object) this;
		return AcrossEdges.shown(self.getLevel(), original.call(catenary), Vec3.atCenterOf(self.getBlockPos()));
	}
}

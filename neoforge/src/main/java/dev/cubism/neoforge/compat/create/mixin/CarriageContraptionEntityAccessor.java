package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(CarriageContraptionEntity.class)
public interface CarriageContraptionEntityAccessor {
	@Accessor("serverPrevPos")
	void cubism$setServerPrevPos(Vec3 pos);
}

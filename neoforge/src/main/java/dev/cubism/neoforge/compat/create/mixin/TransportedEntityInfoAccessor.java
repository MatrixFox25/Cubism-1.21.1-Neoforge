package dev.cubism.neoforge.compat.create.mixin;

import com.simibubi.create.content.kinetics.belt.transport.BeltMovementHandler;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BeltMovementHandler.TransportedEntityInfo.class)
public interface TransportedEntityInfoAccessor {
	@Accessor("lastCollidedPos")
	BlockPos cubism$lastCollidedPos();
}

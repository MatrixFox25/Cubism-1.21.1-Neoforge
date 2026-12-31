package dev.cubism.compat.alternate_current.mixin;

import alternate.current.wire.Node;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = Node.class, remap = false)
public interface NodeAccessor {
	@Accessor("pos")
	BlockPos cubism$pos();

	@Accessor("level")
	ServerLevel cubism$level();
}

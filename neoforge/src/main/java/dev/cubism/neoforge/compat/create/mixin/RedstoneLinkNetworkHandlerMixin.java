package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
import com.simibubi.create.infrastructure.config.AllConfigs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RedstoneLinkNetworkHandler.class)
public abstract class RedstoneLinkNetworkHandlerMixin {
	/**
	 * The range of a redstone link is the distance on the cube. In storage two faces lie far apart. Sable replaces this
	 * call, so a change of the method itself would do nothing with it.
	 */
	@WrapOperation(method = "updateNetworkOf", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/redstone/link/RedstoneLinkNetworkHandler;withinRange(Lcom/simibubi/create/content/redstone/link/IRedstoneLinkable;Lcom/simibubi/create/content/redstone/link/IRedstoneLinkable;)Z"))
	private boolean cubism$rangeOverEdge(IRedstoneLinkable from, IRedstoneLinkable to, Operation<Boolean> original, LevelAccessor level) {
		if (AcrossEdges.motion(level, from.getLocation(), to.getLocation()) == null) {
			return original.call(from, to);
		}
		BlockPos shown = AcrossEdges.shown(level, to.getLocation(), from.getLocation());
		return from.getLocation().closerThan(shown, AllConfigs.server().logistics.linkRange.get());
	}
}

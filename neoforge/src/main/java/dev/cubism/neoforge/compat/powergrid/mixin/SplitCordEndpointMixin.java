package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.BlockWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.powercord.SplitCordEndpoint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The two strands at the end of a cord can go to terminals on two faces. */
@Mixin(SplitCordEndpoint.class)
public abstract class SplitCordEndpointMixin {
	@Shadow
	private BlockWireEndpoint endpoint1;

	@WrapOperation(method = "getExactPosition", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$betweenStrandsAcrossEdge(BlockWireEndpoint second, Level level, Operation<Vec3> original) {
		return AcrossEdges.shown(level, original.call(second, level), this.endpoint1.getExactPosition(level));
	}
}

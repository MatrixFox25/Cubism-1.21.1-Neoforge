package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.HangingWireEntity;
import org.patryk3211.powergrid.electricity.wire.IWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.powercord.CordEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** A wire that hangs between two faces has its second end where it shows on the face of the first. */
@Mixin({HangingWireEntity.class, CordEntity.class})
public abstract class WireEndsMixin {
	@Shadow(remap = false)
	public Vec3 terminalPos1;

	@WrapOperation(method = "grabEndpointPositions", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/IWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$secondEndAcrossEdge(IWireEndpoint endpoint, Level level, Operation<Vec3> original) {
		return AcrossEdges.shown(level, original.call(endpoint, level), this.terminalPos1);
	}
}

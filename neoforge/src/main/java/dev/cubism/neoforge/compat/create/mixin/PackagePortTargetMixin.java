package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.logistics.packagePort.PackagePortBlockEntity;
import com.simibubi.create.content.logistics.packagePort.PackagePortTarget;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A frogport reaches for a chain, and a postbox belongs to a station, that can be on the next face. */
@Mixin({PackagePortTarget.ChainConveyorFrogportTarget.class, PackagePortTarget.TrainStationFrogportTarget.class})
public abstract class PackagePortTargetMixin {
	@ModifyReturnValue(method = "getExactTargetLocation", at = @At("RETURN"))
	private Vec3 cubism$whereItShows(Vec3 target, PackagePortBlockEntity port, LevelAccessor level, BlockPos pos) {
		return target == Vec3.ZERO ? target : CubeTracks.shown(AcrossEdges.layout(level), target, Vec3.atCenterOf(pos));
	}
}

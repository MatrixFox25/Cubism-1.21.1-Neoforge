package dev.cubism.client.compat.sable.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.compat.sable.ShipSeams;
import dev.cubism.cube.SeamLayout;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.companion.math.Pose3dc;
import dev.ryanhcode.sable.network.client.SubLevelSnapshotInterpolator;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Two poses of a ship on either side of a crossing are in two regions, and a pose between them was in the void between those. */
@Mixin(value = SubLevelSnapshotInterpolator.class, remap = false)
public abstract class SubLevelSnapshotInterpolatorMixin {
	@WrapOperation(
		method = "getSampleAt",
		at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/companion/math/Pose3d;lerp(Ldev/ryanhcode/sable/companion/math/Pose3dc;D)Ldev/ryanhcode/sable/companion/math/Pose3d;")
	)
	private Pose3d cubism$goOnAcrossSeam(Pose3d before, Pose3dc after, double factor, Operation<Pose3d> original) {
		cubism$moveTo(before, after);
		return original.call(before, after, factor);
	}

	@WrapOperation(
		method = "getSampleAt",
		at = @At(
			value = "INVOKE",
			target = "Ldev/ryanhcode/sable/companion/math/Pose3dc;lerp(Ldev/ryanhcode/sable/companion/math/Pose3dc;DLdev/ryanhcode/sable/companion/math/Pose3d;)Ldev/ryanhcode/sable/companion/math/Pose3d;"
		)
	)
	private Pose3d cubism$blendAcrossSeam(Pose3dc before, Pose3dc after, double factor, Pose3d dest, Operation<Pose3d> original) {
		Pose3d turned = new Pose3d(before);
		cubism$moveTo(turned, after);
		return original.call(turned, after, factor, dest);
	}

	@Unique
	private static void cubism$moveTo(Pose3d pose, Pose3dc other) {
		SeamLayout layout = SeamLayout.of(Minecraft.getInstance().level);
		if (layout != null) {
			ShipSeams.moveInto(layout, pose, ShipSeams.region(layout, other.position()));
		}
	}
}

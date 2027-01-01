package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorHandler;
import dev.cubism.neoforge.client.compat.create.EdgePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BeltConnectorHandler.class)
public abstract class BeltConnectorHandlerMixin {
	/** Create shows a straight belt between the two shafts. Over an edge the dust goes along the cells, or red at the shafts where no belt fits. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;closerThan(Lnet/minecraft/core/Vec3i;D)Z"))
	private static boolean cubism$showOverEdge(BlockPos selected, Vec3i first, double distance, Operation<Boolean> original) {
		ClientLevel level = Minecraft.getInstance().level;
		BlockPos from = new BlockPos(first);
		if (AcrossEdges.motion(level, from, selected) == null) {
			return original.call(selected, first, distance);
		}
		if (!original.call(AcrossEdges.shown(level, selected, from), first, distance)) {
			return false;
		}
		List<EdgeBelt.Step> cells = EdgeBelt.between(level, from, selected);
		if (cells == null) {
			cubism$dust(level, from, false);
			cubism$dust(level, selected, false);
		} else {
			cells.forEach(cell -> cubism$dust(level, cell.pos(), true));
		}
		return false;
	}

	@Unique
	private static void cubism$dust(ClientLevel level, BlockPos pos, boolean fits) {
		if (level.random.nextInt(2) == 0) {
			Vec3 at = EdgePose.seen(Vec3.atCenterOf(pos));
			level.addParticle(new DustParticleOptions(new Vector3f(fits ? 0.3F : 0.9F, fits ? 0.9F : 0.3F, 0.5F), 1.0F),
				at.x + level.random.nextDouble() - 0.5, at.y, at.z + level.random.nextDouble() - 0.5, 0.0, 0.0, 0.0);
		}
	}
}

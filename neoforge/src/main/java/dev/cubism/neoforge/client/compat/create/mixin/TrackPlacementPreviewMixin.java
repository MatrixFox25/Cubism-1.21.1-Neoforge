package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackPlacement;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import net.createmod.catnip.outliner.Outline;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The lines that show a curve before it is laid draw on the face where the player stands. */
@Mixin(TrackPlacement.class)
public abstract class TrackPlacementPreviewMixin {
	@ModifyExpressionValue(method = "clientTick", at = @At(value = "FIELD", target = "Lcom/simibubi/create/content/trains/track/TrackPlacement$PlacementInfo;curve:Lcom/simibubi/create/content/trains/track/BezierConnection;", ordinal = 1))
	private static BezierConnection cubism$curveWhereSeen(BezierConnection curve) {
		Minecraft minecraft = Minecraft.getInstance();
		SeamLayout layout = AcrossEdges.layout(minecraft.level);
		return layout == null || EdgeCurve.motion(curve) == null ? curve : EdgeCurve.shown(layout, curve, minecraft.player.position());
	}

	@WrapOperation(method = {"clientTick", "line"}, at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/outliner/Outliner;showLine(Ljava/lang/Object;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Lnet/createmod/catnip/outliner/Outline$OutlineParams;"))
	private static Outline.OutlineParams cubism$lineWhereSeen(Outliner outliner, Object key, Vec3 from, Vec3 to, Operation<Outline.OutlineParams> original) {
		Minecraft minecraft = Minecraft.getInstance();
		SeamLayout layout = AcrossEdges.layout(minecraft.level);
		Vec3 near = minecraft.player.position();
		return original.call(outliner, key, CubeTracks.shown(layout, from, near), CubeTracks.shown(layout, to, near));
	}

	/** The blocks around the pointer, green where a track fits and red where not. */
	@ModifyArg(method = "clientTick", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
	private static Object cubism$hintWhereSeen(Object pos) {
		Minecraft minecraft = Minecraft.getInstance();
		return AcrossEdges.shown(minecraft.level, (BlockPos) pos, minecraft.player.blockPosition());
	}
}

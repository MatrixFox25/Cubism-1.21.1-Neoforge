package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.ITrackBlock;
import com.simibubi.create.content.trains.track.TrackPlacement;
import com.simibubi.create.content.trains.track.TrackPlacement.PlacementInfo;
import dev.cubism.neoforge.compat.create.EdgeCurve;
import net.createmod.catnip.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A track that is picked on one face and led to the next becomes a curve over the edge ({@link EdgeCurve.Plan}). Create
 * measures its curves from above, so for this one its measures are passed over, and it does the rest: it counts and takes
 * the items, lays the tracks and joins them.
 */
@Mixin(TrackPlacement.class)
public abstract class TrackPlacementMixin {
	@ModifyVariable(method = "tryConnect", at = @At("HEAD"), argsOnly = true)
	private static BlockState cubism$plan(BlockState state, Level level, Player player, BlockPos pos, BlockState same, ItemStack stack, boolean girder, boolean widest, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		plan.set(EdgeCurve.Plan.of(level, stack.get(AllDataComponents.TRACK_CONNECTING_FROM), pos, state));
		return plan.get() == null ? state : plan.get().state2();
	}

	private static boolean cubism$laid(EdgeCurve.Plan plan) {
		return plan != null && plan.refused() == null;
	}

	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/trains/track/ITrackBlock;getNearestTrackAxis(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/phys/Vec3;)Lnet/createmod/catnip/data/Pair;"))
	private static Pair<Vec3, AxisDirection> cubism$towardEdge(ITrackBlock track, BlockGetter level, BlockPos pos, BlockState state, Vec3 look, Operation<Pair<Vec3, AxisDirection>> original, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		return cubism$laid(plan.get()) ? Pair.of(plan.get().way2(), AxisDirection.NEGATIVE) : original.call(track, level, pos, state, look);
	}

	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private static Object cubism$fromTowardEdge(ItemStack stack, DataComponentType<?> type, Operation<Object> original, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		return cubism$laid(plan.get()) ? plan.get().from() : original.call(stack, type);
	}

	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;distSqr(Lnet/minecraft/core/Vec3i;)D"))
	private static double cubism$distanceOverEdge(BlockPos from, Vec3i to, Operation<Double> original, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		return plan.get() == null ? original.call(from, to) : plan.get().distanceSqr();
	}

	/** Both ways are the right ones already: the first goes to the second end, and the second does not have to turn around. */
	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/world/phys/Vec3;dot(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$firstWay(Vec3 way, Vec3 to, Operation<Double> original, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		return plan.get() == null ? original.call(way, to) : 1.0;
	}

	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;dot(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$secondWay(Vec3 way, Vec3 to, Operation<Double> original, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		return plan.get() == null ? original.call(way, to) : -1.0;
	}

	@Inject(method = "tryConnect", cancellable = true, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/createmod/catnip/math/VecHelper;intersect(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction$Axis;)[D"))
	private static void cubism$refuse(CallbackInfoReturnable<PlacementInfo> cir, @Local PlacementInfo info, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		if (plan.get() != null && plan.get().refused() != null) {
			cir.setReturnValue(info.withMessage(plan.get().refused()).tooJumbly());
		}
	}

	/** Without a crossing of the two ways as seen from above, Create leaves the size of the curve alone. */
	@WrapOperation(method = "tryConnect", at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/math/VecHelper;intersect(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/core/Direction$Axis;)[D"))
	private static double[] cubism$sizeOverEdge(Vec3 p1, Vec3 p2, Vec3 r, Vec3 s, Axis plane, Operation<double[]> original, @Local PlacementInfo info, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		if (plan.get() == null) {
			return original.call(p1, p2, r, s, plane);
		}
		((PlacementInfoAccessor) info).cubism$end1Extent(plan.get().extent1());
		((PlacementInfoAccessor) info).cubism$end2Extent(plan.get().extent2());
		return null;
	}

	@ModifyExpressionValue(method = "tryConnect", at = @At(value = "NEW", target = "(Lnet/createmod/catnip/data/Couple;Lnet/createmod/catnip/data/Couple;Lnet/createmod/catnip/data/Couple;Lnet/createmod/catnip/data/Couple;ZZLcom/simibubi/create/content/trains/track/TrackMaterial;)Lcom/simibubi/create/content/trains/track/BezierConnection;"))
	private static BezierConnection cubism$overEdge(BezierConnection curve, @Share("plan") LocalRef<EdgeCurve.Plan> plan) {
		if (plan.get() != null) {
			((EdgeCurve) curve).cubism$motion(plan.get().motion());
		}
		return curve;
	}
}

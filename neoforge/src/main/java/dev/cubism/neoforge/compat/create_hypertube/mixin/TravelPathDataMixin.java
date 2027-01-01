package dev.cubism.neoforge.compat.create_hypertube.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.pedrorok.hypertube.core.connection.interfaces.ITubeConnection;
import com.pedrorok.hypertube.core.travel.TravelPathData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create_hypertube.EdgeTubes;
import java.util.ArrayList;
import java.util.Collection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The path of a ride: each point of it lies on the face that it goes over. */
@Mixin(value = TravelPathData.class, remap = false)
public abstract class TravelPathDataMixin {
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$firstOverEdge(BlockPos pos, Direction side, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.owner(level, original.call(pos, side));
	}

	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/travel/TravelPathData;addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;)V"))
	private void cubism$enterOverEdge(TravelPathData self, BlockPos pos, Level level, Direction side, Operation<Void> original, @Local(argsOnly = true) BlockPos entrance) {
		original.call(self, pos, level, AcrossEdges.turn(level, entrance, pos, side));
	}

	@WrapOperation(method = "addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;ZLnet/minecraft/core/Direction;)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;relative(Lnet/minecraft/core/Direction;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$nextOverEdge(BlockPos pos, Direction side, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.owner(level, original.call(pos, side));
	}

	@WrapOperation(method = "addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;ZLnet/minecraft/core/Direction;)V", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/connection/interfaces/ITubeConnection;canTravelConnect(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z"))
	private boolean cubism$joinOverEdge(ITubeConnection tube, LevelAccessor level, BlockPos next, Direction side, Operation<Boolean> original, @Local(argsOnly = true) BlockPos pos) {
		return original.call(tube, level, next, AcrossEdges.turn(level, pos, next, side));
	}

	@WrapOperation(method = "addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;ZLnet/minecraft/core/Direction;)V", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/travel/TravelPathData;addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;)V"))
	private void cubism$goOnOverEdge(TravelPathData self, BlockPos next, Level level, Direction side, Operation<Void> original, @Local(argsOnly = true) BlockPos pos) {
		original.call(self, next, level, AcrossEdges.turn(level, pos, next, side));
	}

	@WrapOperation(method = "addCurvedTravelPoint", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$endOverEdge(BlockPos pos, Vec3i way, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return EdgeTubes.owner(level, original.call(pos, way));
	}

	@WrapOperation(method = "addCurvedTravelPoint", at = @At(value = "INVOKE", target = "Ljava/util/ArrayList;addAll(Ljava/util/Collection;)Z"))
	private boolean cubism$pointsOverEdge(ArrayList<Vec3> path, Collection<Vec3> points, Operation<Boolean> original, @Local(argsOnly = true) Level level) {
		return original.call(path, points.stream().map(point -> EdgeTubes.owner(level, point)).toList());
	}

	@WrapOperation(method = "addCurvedTravelPoint", at = @At(value = "INVOKE", target = "Lcom/pedrorok/hypertube/core/travel/TravelPathData;addTravelPoint(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/Direction;)V"))
	private void cubism$leaveCurveOverEdge(TravelPathData self, BlockPos end, Level level, Direction side, Operation<Void> original, @Local(ordinal = 1) BlockPos first) {
		original.call(self, end, level, side == null ? null : AcrossEdges.turn(level, first, end, side));
	}
}

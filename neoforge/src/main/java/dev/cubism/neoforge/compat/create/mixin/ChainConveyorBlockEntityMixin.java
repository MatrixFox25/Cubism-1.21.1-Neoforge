package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorPackage;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeChain;
import dev.cubism.seam.SeamInteraction;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChainConveyorBlockEntity.class)
public abstract class ChainConveyorBlockEntityMixin {
	@Shadow
	public Map<BlockPos, ChainConveyorBlockEntity.ConnectionStats> connectionStats;

	@Shadow
	public boolean reversed;

	@Unique
	private BlockEntity cubism$self() {
		return (BlockEntity) (Object) this;
	}

	/** Vertical Chain Conveyors gives these blocks a facing. A wheel that does not lie flat is for the mixins of that mod. */
	@Unique
	private static boolean cubism$flat(BlockState state) {
		return state.getOptionalValue(BlockStateProperties.FACING).orElse(Direction.DOWN) == Direction.DOWN;
	}

	@WrapMethod(method = "calculateConnectionStats")
	private void cubism$statsOverEdge(BlockPos connection, Operation<Void> original) {
		BlockEntity self = this.cubism$self();
		if (EdgeChain.over(self.getLevel(), self.getBlockPos(), connection) && cubism$flat(self.getBlockState())
			&& cubism$flat(self.getLevel().getBlockState(self.getBlockPos().offset(connection)))) {
			boolean back = ((ChainConveyorBlockEntity) self).getSpeed() < 0.0F;
			this.connectionStats.put(connection, EdgeChain.stats(self.getLevel(), self.getBlockPos(), connection, back));
		} else {
			original.call(connection);
		}
	}

	/** A package that comes to the other wheel goes on at an angle of the face of that. */
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;wrapAngle(F)F"))
	private float cubism$arriveOverEdge(ChainConveyorBlockEntity self, float angle, Operation<Float> original, @Local BlockPos target) {
		return EdgeChain.over(self.getLevel(), self.getBlockPos(), target) ? EdgeChain.arriving(self.getLevel(), self.getBlockPos(), target, this.reversed)
			: original.call(self, angle);
	}

	@WrapOperation(method = {"tick", "spawnDestroyParticles"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atLowerCornerOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$lengthOverEdge(Vec3i connection, Operation<Vec3> original) {
		return original.call(EdgeChain.way(this.cubism$self().getLevel(), this.cubism$self().getBlockPos(), new BlockPos(connection)));
	}

	@ModifyArg(method = "chainDestroyed", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;getChainCost(Lnet/minecraft/core/BlockPos;)I"))
	private BlockPos cubism$costOverEdge(BlockPos connection) {
		return EdgeChain.way(this.cubism$self().getLevel(), this.cubism$self().getBlockPos(), connection);
	}

	/** The client moves a package on from where it was last. That place turns with the package when it comes to the next face. */
	@Inject(method = "tickBoxVisuals(Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorPackage;)V", at = @At("HEAD"))
	private void cubism$turnPackage(ChainConveyorPackage box, CallbackInfo ci) {
		BlockEntity self = this.cubism$self();
		if (box.worldPosition == null) {
			return;
		}
		ChainConveyorPackage.ChainConveyorPackagePhysicsData data = box.physicsData(self.getLevel());
		int[] m = data.pos == null ? null : AcrossEdges.motion(self.getLevel(), BlockPos.containing(data.pos), self.getBlockPos());
		if (m == null) {
			return;
		}
		data.pos = SeamInteraction.move(m, data.pos);
		data.prevPos = SeamInteraction.move(m, data.prevPos);
		data.targetPos = SeamInteraction.move(m, data.targetPos);
		data.prevTargetPos = SeamInteraction.move(m, data.prevTargetPos);
		data.motion = SeamInteraction.rotate(m, data.motion);
		data.yaw = box.yaw;
		data.prevYaw = box.yaw;
	}
}

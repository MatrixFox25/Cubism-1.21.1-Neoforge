package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.ResidualChainResult;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** A chain reads and changes its cogwheels where they are stored. */
@Mixin(value = CogwheelChain.class, remap = false)
public abstract class CogwheelChainMixin {
	@WrapOperation(method = {"checkIntegrity", "destroy"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;offset(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$cogOverEdge(BlockPos pos, Vec3i way, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		return AcrossEdges.stored(level, original.call(pos, way));
	}

	@WrapOperation(method = "checkIntegrity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$turnedCog(Level level, BlockPos pos, Operation<BlockState> original, @Local(argsOnly = true) BlockPos first) {
		return EdgeCogs.turned(level, original.call(level, pos), pos, first);
	}

	@WrapMethod(method = "placeInLevel")
	private void cubism$placeOnOwnFace(Level level, PlacingCogwheelChain source, boolean creative, Operation<Void> original) {
		ResidualChainResult turned = EdgeCogs.ownFace(level, (CogwheelChain) (Object) this, source);
		if (turned == null) {
			original.call(level, source, creative);
		} else {
			turned.chain().placeInLevel(level, turned.placingChain(), creative);
		}
	}

	@WrapOperation(method = "placeInLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
	private BlockEntity cubism$placeOverEdge(Level level, BlockPos pos, Operation<BlockEntity> original) {
		return original.call(level, AcrossEdges.stored(level, pos));
	}

	@ModifyArg(method = "placeChainCogwheelInLevel", at = @At(value = "INVOKE", target = "Lcom/cake/azimuth/behaviour/SuperBlockEntityBehaviour;getOrThrow(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lcom/simibubi/create/foundation/blockEntity/behaviour/BehaviourType;)Lcom/simibubi/create/foundation/blockEntity/behaviour/BlockEntityBehaviour;"))
	private BlockPos cubism$placeCogOverEdge(BlockPos pos, @Local(argsOnly = true) Level level) {
		return AcrossEdges.stored(level, pos);
	}

	@WrapOperation(method = "placeChainCogwheelInLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;subtract(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/core/BlockPos;"))
	private BlockPos cubism$wayToFirst(BlockPos first, Vec3i cog, Operation<BlockPos> original, @Local(argsOnly = true) Level level) {
		BlockPos stored = AcrossEdges.stored(level, new BlockPos(cog));
		return original.call(AcrossEdges.shown(level, first, stored), stored);
	}

	@WrapOperation(method = "createDestroyEffects", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;sendParticles(Lnet/minecraft/core/particles/ParticleOptions;DDDIDDDD)I"))
	private int cubism$particlesOverEdge(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double dx, double dy, double dz, double speed, Operation<Integer> original) {
		Vec3 pos = AcrossEdges.stored(level, new Vec3(x, y, z));
		return original.call(level, particle, pos.x, pos.y, pos.z, count, dx, dy, dz, speed);
	}
}

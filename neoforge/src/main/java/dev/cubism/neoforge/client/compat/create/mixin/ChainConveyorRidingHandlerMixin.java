package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorBlockEntity;
import com.simibubi.create.content.kinetics.chainConveyor.ChainConveyorRidingHandler;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeChain;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The player that hangs on a chain over an edge comes to the next face on the way, while the chain stays with its conveyor. */
@Mixin(ChainConveyorRidingHandler.class)
public abstract class ChainConveyorRidingHandlerMixin {
	@Shadow
	public static BlockPos ridingChainConveyor;
	@Shadow
	public static BlockPos ridingConnection;
	@Shadow
	public static int catchingUp;

	@Unique
	private static int cubism$face;

	/** The player hangs down another way at once after a crossing. That is far enough from the chain for Create to let go. */
	@Inject(method = "clientTick", at = @At("HEAD"))
	private static void cubism$holdOn(CallbackInfo ci) {
		Minecraft minecraft = Minecraft.getInstance();
		var layout = ridingChainConveyor == null ? null : AcrossEdges.layout(minecraft.level);
		if (layout == null) {
			return;
		}
		int face = SeamInteraction.regionFace(layout, minecraft.player.getX(), minecraft.player.getZ());
		if (face != cubism$face) {
			cubism$face = face;
			catchingUp = 20;
		}
	}

	@WrapOperation(method = "clientTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;subtract(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$chainOnFace(Vec3 target, Vec3 from, Operation<Vec3> original) {
		return original.call(CubeTracks.shown(AcrossEdges.layout(Minecraft.getInstance().level), target, from), from);
	}

	@WrapOperation(method = "updateTargetPosition", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/simibubi/create/content/kinetics/chainConveyor/ChainConveyorBlockEntity;wrapAngle(F)F"))
	private static float cubism$arriveOverEdge(ChainConveyorBlockEntity conveyor, float angle, Operation<Float> original) {
		return EdgeChain.over(conveyor.getLevel(), conveyor.getBlockPos(), ridingConnection)
			? EdgeChain.arriving(conveyor.getLevel(), conveyor.getBlockPos(), ridingConnection, conveyor.reversed) : original.call(conveyor, angle);
	}

	/** The player leaves a wheel on the chain that lies nearest to the look. */
	@WrapOperation(method = "updateTargetPosition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;atLowerCornerOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$wayAsSeen(Vec3i connection, Operation<Vec3> original, Minecraft minecraft, ChainConveyorBlockEntity conveyor) {
		Vec3 way = original.call(EdgeChain.way(conveyor.getLevel(), conveyor.getBlockPos(), new BlockPos(connection)));
		int[] m = AcrossEdges.motion(conveyor.getLevel(), conveyor.getBlockPos(), minecraft.player.blockPosition());
		return m == null ? way : SeamInteraction.rotate(m, way);
	}
}

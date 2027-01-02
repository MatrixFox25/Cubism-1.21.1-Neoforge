package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.ropeways.EdgeRopes;
import net.liukrast.ropeways.world.level.ropeway.RollerSounds;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RollerSounds.class, remap = false)
public abstract class RollerSoundsMixin {
	@WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$heardOverEdge(ServerPlayer player, Vec3 wheel, Operation<Double> original) {
		return original.call(player, AcrossEdges.shown(player.level(), wheel, player.position()));
	}

	@WrapOperation(method = "play", at = @At(value = "INVOKE", target = "Lnet/liukrast/ropeways/world/level/ropeway/RopePath;point(D)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$soundOnFace(RopePath path, double s, Operation<Vec3> original, @Local(argsOnly = true) ServerLevel level) {
		return original.call(EdgeRopes.at(level, path, s), s);
	}
}

package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.content.wire.WireSync;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import dev.cubism.neoforge.compat.electroenergetics.ChunksAcrossEdges;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

/** A player gets the wires of the other faces that they see too. */
@Mixin(WireSync.class)
public abstract class WireSyncMixin {
	@Shadow(remap = false)
	@Final
	private ServerLevel level;

	@WrapOperation(method = "handlePlayerEnterNewSection", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/content/wire/WireSync$ChunkCuboidEntry;equals(Ljava/lang/Object;)Z"))
	private boolean cubism$withOtherFaces(@Coerce Object before, Object now, Operation<Boolean> original, @Local(argsOnly = true) ServerPlayer player) {
		SeamLayout layout = SeamLayout.of(this.level);
		if (layout != null) {
			LongOpenHashSet others = new LongOpenHashSet();
			layout.collectNeighborChunks(player.getBlockX(), player.getBlockY(), player.getBlockZ(), WireSync.getViewDistance() + 1, others);
			((ChunksAcrossEdges) now).cubism$others(others);
		}
		return original.call(before, now);
	}
}

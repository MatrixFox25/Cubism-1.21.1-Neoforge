package dev.cubism.compat.lostcities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.cube.SeamLayout;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lost Cities collects the blocks of a chunk and writes them into the sections, past the region that refuses blocks
 * outside the wedge. What it has read there, the stone or air that the region shows, it would write too.
 */
@Mixin(targets = "mcjty.lostcities.worldgen.ChunkDriver$SectionCache", remap = false)
public abstract class SectionCacheMixin {
	/** The west and north block of the chunk, not chunk coordinates. */
	@Shadow
	@Final
	private int cx;

	@Shadow
	@Final
	private int cz;

	@Unique
	private @Nullable SeamLayout cubism$layout;

	@Inject(method = "<init>", at = @At("RETURN"))
	private void cubism$findCube(LevelAccessor level, int cx, int cz, CallbackInfo ci) {
		this.cubism$layout = level instanceof WorldGenLevel worldGen ? SeamLayout.of(worldGen.getLevel()) : null;
	}

	@WrapOperation(method = "generate", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;setBlockState(IIILnet/minecraft/world/level/block/state/BlockState;Z)Lnet/minecraft/world/level/block/state/BlockState;"))
	private BlockState cubism$insideWedge(
		LevelChunkSection section, int x, int y, int z, BlockState state, boolean lock, Operation<BlockState> original,
		@Local(ordinal = 1) int sectionY
	) {
		SeamLayout layout = this.cubism$layout;
		if (layout != null && !layout.insideWedge(this.cx + x, sectionY + y, this.cz + z)) {
			return state;
		}
		return original.call(section, x, y, z, state, lock);
	}
}

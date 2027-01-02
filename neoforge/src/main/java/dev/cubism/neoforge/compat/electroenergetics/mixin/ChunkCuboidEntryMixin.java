package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.cubism.neoforge.compat.electroenergetics.ChunksAcrossEdges;
import it.unimi.dsi.fastutil.longs.LongIterator;
import it.unimi.dsi.fastutil.longs.LongIterators;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.longs.LongSets;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.george_vi.electroenergetics.content.wire.WireSync$ChunkCuboidEntry")
public abstract class ChunkCuboidEntryMixin implements ChunksAcrossEdges {
	@Unique
	private LongSet cubism$others = LongSets.EMPTY_SET;

	@Override
	public LongSet cubism$others() {
		return this.cubism$others;
	}

	@Override
	public void cubism$others(LongSet chunks) {
		this.cubism$others = chunks;
	}

	@ModifyReturnValue(method = "includes(II)Z", at = @At("RETURN"))
	private boolean cubism$includesOthers(boolean included, int x, int z) {
		return included || this.cubism$others.contains(ChunkPos.asLong(x, z));
	}

	@ModifyReturnValue(method = "iterator", at = @At("RETURN"))
	private LongIterator cubism$andOthers(LongIterator chunks) {
		return LongIterators.concat(chunks, this.cubism$others.iterator());
	}

	@ModifyReturnValue(method = "equals", at = @At("RETURN"))
	private boolean cubism$sameOthers(boolean equal, Object other) {
		return equal && this.cubism$others.equals(((ChunksAcrossEdges) other).cubism$others());
	}
}

package dev.cubism.compat.lostcities.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.compat.lostcities.CityLimits;
import mcjty.lostcities.worldgen.ChunkDriver;
import mcjty.lostcities.worldgen.IDimensionInfo;
import mcjty.lostcities.worldgen.LostCityTerrainFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = LostCityTerrainFeature.class, remap = false)
public abstract class LostCityTerrainFeatureMixin {
	@Shadow
	@Final
	public IDimensionInfo provider;

	@Shadow
	public abstract ChunkDriver getDriver();

	/** The bottom of the storage is the middle of the cube or beyond it, and the core has bedrock of its own. */
	@WrapOperation(
		method = "doCityChunk",
		at = @At(value = "INVOKE", target = "Lmcjty/lostcities/worldgen/ChunkDriver;setBlockRange(IIIILnet/minecraft/world/level/block/state/BlockState;)V", ordinal = 0)
	)
	private void cubism$noBedrockFloor(ChunkDriver driver, int x, int y, int z, int y2, BlockState state, Operation<Void> original) {
		if (CityLimits.layout(this.provider) == null) {
			original.call(driver, x, y, z, y2, state);
		}
	}

	@ModifyVariable(method = "moveDown", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int cubism$keepHillAtEdge(int height, int x, int z) {
		return height + this.cubism$freedom(x, z);
	}

	@ModifyVariable(method = "moveUp", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int cubism$keepValleyAtEdge(int height, int x, int z) {
		return Math.max(height - this.cubism$freedom(x, z), this.provider.getWorld().getMinBuildHeight());
	}

	@Unique
	private int cubism$freedom(int x, int z) {
		BlockPos corner = this.getDriver().getPrimer().getPos().getWorldPosition();
		return CityLimits.freedom(CityLimits.layout(this.provider), corner.offset(x, 0, z));
	}
}

package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.shape.ChainCoordinateSpace;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeSpace;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value = ChainCoordinateSpace.class, remap = false)
public abstract class ChainCoordinateSpaceMixin implements EdgeSpace {
	@Shadow
	@Final
	private BlockPos controllerPos;
	@Unique
	private Level cubism$level;

	@ModifyReturnValue(method = {"forLogical", "forRender"}, at = @At("RETURN"))
	private static ChainCoordinateSpace cubism$keepLevel(ChainCoordinateSpace space, @Local(argsOnly = true) Level level) {
		((EdgeSpace) space).cubism$in(level);
		return space;
	}

	@ModifyVariable(method = "toLocal", at = @At("HEAD"), argsOnly = true)
	private Vec3 cubism$onFaceOfFirst(Vec3 pos) {
		return this.cubism$near(pos, Vec3.atCenterOf(this.controllerPos));
	}

	@Override
	public void cubism$in(Level level) {
		this.cubism$level = level;
	}

	@Override
	public Vec3 cubism$near(Vec3 pos, Vec3 near) {
		return AcrossEdges.shown(this.cubism$level, pos, near);
	}
}

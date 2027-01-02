package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.CubePath;
import dev.cubism.neoforge.compat.ropeways.CubeRope;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(value = RopePath.class, remap = false)
public abstract class RopePathMixin implements CubePath {
	@Unique
	private List<RopeNode> cubism$nodes = List.of();
	@Unique
	private CubeRope cubism$rope;
	@Unique
	private int cubism$face;

	@ModifyReturnValue(method = "build", at = @At("RETURN"))
	private static RopePath cubism$keepNodes(RopePath path, @Local(argsOnly = true) List<RopeNode> nodes) {
		((RopePathMixin) (Object) path).cubism$nodes = nodes;
		return path;
	}

	@WrapMethod(method = "heading")
	private Vec3 cubism$headingOnFace(double s, Operation<Vec3> original) {
		return this.cubism$rope == null ? original.call(s) : this.cubism$rope.heading(this.cubism$face, s);
	}

	@Override
	public List<RopeNode> cubism$nodes() {
		return this.cubism$nodes;
	}

	@Override
	public CubeRope cubism$rope() {
		return this.cubism$rope;
	}

	@Override
	public void cubism$rope(CubeRope rope, int face) {
		this.cubism$rope = rope;
		this.cubism$face = face;
	}
}

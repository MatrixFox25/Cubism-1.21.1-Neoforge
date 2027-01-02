package dev.cubism.neoforge.compat.simulated.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.ryanhcode.sable.sublevel.SubLevel;
import dev.simulated_team.simulated.content.blocks.rope.RopeStrandHolderBehavior;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopeStrandHolderBehavior.class, remap = false)
public abstract class RopeStrandHolderBehaviorMixin extends BlockEntityBehaviour {
	private RopeStrandHolderBehaviorMixin(SmartBlockEntity be) {
		super(be);
	}

	/**
	 * A rope lies in the frame of the face that it starts on, so a block across an edge is where it shows there. The engine
	 * cannot do that for a ship, which is in one place only.
	 */
	@ModifyExpressionValue(method = "createRope", at = @At(value = "INVOKE", target = "Ldev/ryanhcode/sable/ActiveSableCompanion;projectOutOfSubLevel(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
	private Vec3 cubism$endOverEdge(Vec3 end, @Local(ordinal = 0) SubLevel from, @Local(ordinal = 1) SubLevel to) {
		return from == null && to == null ? AcrossEdges.shown(this.blockEntity.getLevel(), end, this.blockEntity.getBlockPos().getCenter()) : end;
	}
}

package dev.cubism.neoforge.compat.ropeways.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.ropeways.TurnedNode;
import net.liukrast.ropeways.world.level.ropeway.RopeNode;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = RopeNode.class, remap = false)
public abstract class RopeNodeMixin implements TurnedNode {
	@Unique
	private int[] cubism$turn;

	@Override
	public int[] cubism$turn() {
		return this.cubism$turn;
	}

	@Override
	public void cubism$turn(int[] turn) {
		this.cubism$turn = turn;
	}

	@ModifyReturnValue(method = "write", at = @At("RETURN"))
	private CompoundTag cubism$writeTurn(CompoundTag tag) {
		if (this.cubism$turn != null) {
			tag.putIntArray("CubismTurn", this.cubism$turn);
		}
		return tag;
	}

	@ModifyReturnValue(method = "read", at = @At("RETURN"))
	private static RopeNode cubism$readTurn(RopeNode node, @Local(argsOnly = true) CompoundTag tag) {
		int[] turn = tag.getIntArray("CubismTurn");
		if (turn.length == 9) {
			((TurnedNode) (Object) node).cubism$turn(turn);
		}
		return node;
	}
}

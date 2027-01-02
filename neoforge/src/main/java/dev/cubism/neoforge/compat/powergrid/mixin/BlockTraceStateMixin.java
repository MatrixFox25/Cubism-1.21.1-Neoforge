package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.utility.BlockTrace;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockTrace.TraceState.class)
public abstract class BlockTraceStateMixin {
	@Shadow
	@Final
	public Level world;

	/** What holds the wire, and what is in its way, is the real block. */
	@WrapOperation(method = {"isSupport", "insideShape"}, at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/utility/BlockTrace$TraceState;transform(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$placeOfRealBlock(BlockTrace.TraceState state, Vec3i cell, Operation<Vec3> original) {
		Vec3 place = original.call(state, cell);
		BlockPos pos = BlockPos.containing(place);
		BlockPos owner = AcrossEdges.owner(this.world, pos);
		int[] m = owner == null ? null : AcrossEdges.motion(this.world, pos, owner);
		return m == null ? place : SeamInteraction.move(m, place);
	}
}

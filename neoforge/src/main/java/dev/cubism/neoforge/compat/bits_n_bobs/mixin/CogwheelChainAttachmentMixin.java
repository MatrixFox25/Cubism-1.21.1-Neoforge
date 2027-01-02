package dev.cubism.neoforge.compat.bits_n_bobs.mixin;

import com.kipti.bnb.content.kinetics.cogwheel_chain.attachment.CogwheelChainAttachment;
import com.kipti.bnb.content.kinetics.cogwheel_chain.segment.CogwheelChainSegment;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** What hangs on a chain is on the face that the chain goes over there. */
@Mixin(value = CogwheelChainAttachment.class, remap = false)
public abstract class CogwheelChainAttachmentMixin {
	@Shadow
	@Final
	private BlockPos controllerPos;

	@Shadow
	public abstract Vec3 getCurrentPositionIfPresent(Level level, float offset);

	@ModifyReturnValue(method = "getCurrentPositionIfPresent", at = @At("RETURN"))
	private Vec3 cubism$onOwnFace(Vec3 pos, @Local(argsOnly = true) Level level) {
		return pos == null ? null : AcrossEdges.stored(level, pos);
	}

	@ModifyReturnValue(method = "getCurrentDirection(Lnet/minecraft/world/level/Level;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
	private Vec3 cubism$turnedWay(Vec3 way, @Local(argsOnly = true) Level level, @Local(argsOnly = true) float offset) {
		int[] m = this.cubism$motion(level, offset);
		return m == null ? way : SeamInteraction.rotate(m, way);
	}

	/** A carriage asks a piece of the chain only whether it goes up or down. */
	@ModifyReturnValue(method = "getSegmentAtOffset", at = @At("RETURN"))
	private CogwheelChainSegment cubism$turnedPiece(CogwheelChainSegment piece, @Local(argsOnly = true) Level level, @Local(argsOnly = true) float offset) {
		int[] m = piece == null ? null : this.cubism$motion(level, offset);
		return m == null ? piece : new CogwheelChainSegment(SeamInteraction.rotate(m, piece.fromPosition()), SeamInteraction.rotate(m, piece.toPosition()), piece.type(), piece.startDist(), piece.endDist());
	}

	@Unique
	private int[] cubism$motion(Level level, float offset) {
		Vec3 pos = this.getCurrentPositionIfPresent(level, offset);
		return pos == null ? null : AcrossEdges.motion(level, Vec3.atCenterOf(this.controllerPos), pos);
	}
}

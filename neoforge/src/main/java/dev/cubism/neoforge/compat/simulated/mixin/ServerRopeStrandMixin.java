package dev.cubism.neoforge.compat.simulated.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachment;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.RopeAttachmentPoint;
import dev.simulated_team.simulated.content.blocks.rope.strand.server.ServerRopeStrand;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ServerRopeStrand.class, remap = false)
public abstract class ServerRopeStrandMixin {
	@Shadow @Final private Map<RopeAttachmentPoint, RopeAttachment> attachments;

	/** The engine holds the end where the points of the rope are, in the frame of the face that it starts on. */
	@ModifyExpressionValue(method = "applyAttachment", at = @At(value = "INVOKE", target = "Ldev/simulated_team/simulated/content/blocks/rope/RopeStrandHolderBehavior;getAttachmentPoint()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$endOverEdge(Vec3 end, @Local(argsOnly = true) RopeAttachment attachment, @Local(argsOnly = true) ServerLevel level) {
		RopeAttachment start = this.attachments.get(RopeAttachmentPoint.START);
		return start == null || start.subLevelID() != null || attachment.subLevelID() != null ? end
			: AcrossEdges.shown(level, end, start.blockAttachment().getCenter());
	}
}

package dev.cubism.neoforge.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.track.TrackBlock;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TrackBlock.class)
public abstract class TrackBlockMixin {
	/** A track lies along the look of the player, also when they place it over an edge from the last face. */
	@WrapOperation(method = "getStateForPlacement", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getLookAngle()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$lookOverEdge(Player player, Operation<Vec3> original, BlockPlaceContext context) {
		Vec3 facing = SeamInteraction.placerFacing(context.getLevel(), player, context.getClickedPos());
		return facing == null ? original.call(player) : facing;
	}
}

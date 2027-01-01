package dev.cubism.neoforge.client.compat.bits_n_bobs.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.CogwheelChainCandidate;
import com.kipti.bnb.content.kinetics.cogwheel_chain.graph.PlacingCogwheelChain;
import com.kipti.bnb.content.kinetics.cogwheel_chain.placement.CogwheelChainPlacementInteraction;
import com.kipti.bnb.content.kinetics.cogwheel_chain.types.CogwheelChainType;
import dev.cubism.neoforge.compat.bits_n_bobs.EdgeCogs;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.InputEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The next cogwheel of a new chain goes to the face of the first one. */
@Mixin(value = CogwheelChainPlacementInteraction.class, remap = false)
public abstract class CogwheelChainPlacementInteractionMixin {
	@Shadow
	private static PlacingCogwheelChain currentBuildingChain;
	@Shadow
	private static ResourceKey<Level> currentChainLevel;

	@WrapMethod(method = "rightClickForChain")
	private static void cubism$nextOverEdge(InputEvent.InteractionKeyMappingTriggered event, ClientLevel level, BlockPos pos, BlockState state, CogwheelChainCandidate cog, CogwheelChainType type, ItemStack chains, LocalPlayer player, Operation<Void> original) {
		BlockPos first = currentBuildingChain == null || !level.dimension().equals(currentChainLevel) ? pos : currentBuildingChain.getFirstNode().pos();
		BlockState turned = EdgeCogs.turned(level, state, pos, first);
		original.call(event, level, AcrossEdges.shown(level, pos, first), turned, turned == state ? cog : CogwheelChainCandidate.getForBlock(turned), type, chains, player);
	}
}

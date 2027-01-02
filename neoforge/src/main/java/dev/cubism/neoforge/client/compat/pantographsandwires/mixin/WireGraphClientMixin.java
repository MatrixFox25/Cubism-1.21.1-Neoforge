package dev.cubism.neoforge.client.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.mrjulsen.wires.IWireType;
import de.mrjulsen.wires.WireBatch;
import de.mrjulsen.wires.WireCreationContext;
import de.mrjulsen.wires.graph.WireEdge;
import de.mrjulsen.wires.graph.WireGraphClient;
import de.mrjulsen.wires.graph.WireNode;
import de.mrjulsen.wires.graph.data.WireConnectionData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A wire over an edge, on the client. */
@Mixin(value = WireGraphClient.class, remap = false)
public abstract class WireGraphClientMixin {
	@Shadow
	public abstract Level getLevel();

	/** The first who asks for a graph gives it its level, and a pantograph on a train has the level of its contraption, without a cube. */
	@ModifyReturnValue(method = "getLevel", at = @At("RETURN"))
	private Level cubism$levelOfCube(Level level) {
		ClientLevel world = Minecraft.getInstance().level;
		return world != null && world.dimension() == level.dimension() ? world : level;
	}

	@WrapOperation(method = "addEdge", at = @At(value = "INVOKE", target = "Lde/mrjulsen/wires/IWireType;buildWire(Lde/mrjulsen/wires/WireCreationContext;Lnet/minecraft/world/level/BlockAndTintGetter;Lde/mrjulsen/wires/graph/data/WireConnectionData;Lde/mrjulsen/wires/graph/WireEdge;Lde/mrjulsen/wires/graph/WireNode;Lde/mrjulsen/wires/graph/WireNode;)Lde/mrjulsen/wires/WireBatch;"))
	private WireBatch cubism$buildOverEdge(
		IWireType type, WireCreationContext context, BlockAndTintGetter level, WireConnectionData data, WireEdge edge, WireNode first, WireNode second, Operation<WireBatch> original
	) {
		return EdgeWires.build(this.getLevel(), type, context, level, data, edge, first, second, original);
	}

	@ModifyVariable(method = "getCollisionsInBlock", at = @At("HEAD"), argsOnly = true)
	private BlockPos cubism$pastTheEdge(BlockPos pos) {
		return AcrossEdges.stored(this.getLevel(), pos);
	}
}

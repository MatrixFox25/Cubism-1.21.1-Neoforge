package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import de.mrjulsen.wires.IWireType;
import de.mrjulsen.wires.WireBatch;
import de.mrjulsen.wires.WireCreationContext;
import de.mrjulsen.wires.graph.WireEdge;
import de.mrjulsen.wires.graph.WireGraph;
import de.mrjulsen.wires.graph.WireNode;
import de.mrjulsen.wires.graph.data.WireConnectionData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** A wire over an edge, on the server. */
@Mixin(value = WireGraph.class, remap = false)
public abstract class WireGraphMixin {
	@Shadow @Final private Level level;

	@WrapOperation(method = "updateEdge", at = @At(value = "INVOKE", target = "Lde/mrjulsen/wires/IWireType;buildWire(Lde/mrjulsen/wires/WireCreationContext;Lnet/minecraft/world/level/BlockAndTintGetter;Lde/mrjulsen/wires/graph/data/WireConnectionData;Lde/mrjulsen/wires/graph/WireEdge;Lde/mrjulsen/wires/graph/WireNode;Lde/mrjulsen/wires/graph/WireNode;)Lde/mrjulsen/wires/WireBatch;"))
	private WireBatch cubism$buildOverEdge(
		IWireType type, WireCreationContext context, BlockAndTintGetter level, WireConnectionData data, WireEdge edge, WireNode first, WireNode second, Operation<WireBatch> original
	) {
		return EdgeWires.build(this.level, type, context, level, data, edge, first, second, original);
	}

	@ModifyVariable(method = "getCollisionsInBlock", at = @At("HEAD"), argsOnly = true)
	private BlockPos cubism$pastTheEdge(BlockPos pos) {
		return AcrossEdges.stored(this.level, pos);
	}

	/** What a wire drops falls on the face that is there, and not past it. */
	@ModifyVariable(method = "removeEdge", at = @At("HEAD"), argsOnly = true)
	private @Nullable Vector3d cubism$dropOnItsFace(@Nullable Vector3d pos) {
		return pos == null ? null : EdgeWires.stored(this.level, pos);
	}
}

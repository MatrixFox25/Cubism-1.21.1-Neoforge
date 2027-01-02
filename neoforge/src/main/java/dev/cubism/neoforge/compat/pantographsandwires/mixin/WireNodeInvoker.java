package dev.cubism.neoforge.compat.pantographsandwires.mixin;

import de.mrjulsen.wires.graph.IWireGraph;
import de.mrjulsen.wires.graph.WireNode;
import de.mrjulsen.wires.graph.data.node.NodeData;
import java.util.UUID;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = WireNode.class, remap = false)
public interface WireNodeInvoker {
	@Invoker("<init>")
	static WireNode cubism$create(IWireGraph graph, NodeData data, UUID id) {
		throw new AssertionError();
	}
}

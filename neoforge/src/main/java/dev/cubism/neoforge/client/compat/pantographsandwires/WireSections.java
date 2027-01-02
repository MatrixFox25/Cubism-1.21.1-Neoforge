package dev.cubism.neoforge.client.compat.pantographsandwires;

import de.mrjulsen.wires.decoration.WireDecorationData;
import de.mrjulsen.wires.graph.WireGraphClient;
import de.mrjulsen.wires.graph.WireGraphManager;
import de.mrjulsen.wires.render.WireRenderPoint;
import de.mrjulsen.wires.render.WireRenderPoint.VertexCorner;
import de.mrjulsen.wires.render.WireSegmentRenderData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.pantographsandwires.EdgeWires;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;

/** Pantographs & Wires draws its wires as a part of the sections of the terrain that they go through. */
public final class WireSections {
	private WireSections() {}

	/** True when a section has a wire, so it must be drawn without any block too. */
	public static boolean has(Level level, int x, int y, int z) {
		SectionPos section = SectionPos.of(x, y, z);
		for (WireGraphClient graph : WireGraphManager.getAllClient(level)) {
			if (graph.hasConnectionsInSection(section)) {
				return true;
			}
		}
		return false;
	}

	/** The parts of a wire by section, turned into the frame of the face that stores the section, or null for a wire on one face. */
	public static @Nullable Map<SectionPos, WireSegmentRenderData> split(WireRenderPoint[] points, @Nullable TreeMap<Double, WireDecorationData> decorations) {
		Level level = Minecraft.getInstance().level;
		Map<SectionPos, WireSegmentRenderData> sections = new LinkedHashMap<>();
		SectionPos last = null;
		int[] lastTurn = null;
		boolean over = false;
		for (WireRenderPoint point : points) {
			BlockPos pos = BlockPos.containing(EdgeWires.vec(point.vertex(VertexCorner.CENTER)));
			BlockPos stored = AcrossEdges.stored(level, pos);
			int[] turn = AcrossEdges.motion(level, pos, stored);
			SectionPos section = SectionPos.of(stored);
			if (last != null && !last.equals(section)) {
				// The piece between two sections is a part of the first, and goes on into the second in its frame.
				sections.get(last).add(turned(point, lastTurn).offset(last));
			}
			sections.computeIfAbsent(section, s -> new WireSegmentRenderData()).add(turned(point, turn).offset(section));
			last = section;
			lastTurn = turn;
			over |= turn != null;
		}
		if (!over) {
			return null;
		}
		double length = 0.0;
		for (WireSegmentRenderData part : sections.values()) {
			length += part.finish(decorations, length);
		}
		return sections;
	}

	private static WireRenderPoint turned(WireRenderPoint point, int @Nullable [] m) {
		if (m == null) {
			return point;
		}
		Map<VertexCorner, Vector3d> corners = new EnumMap<>(VertexCorner.class);
		for (VertexCorner corner : VertexCorner.values()) {
			corners.put(corner, EdgeWires.move(m, point.vertex(corner)));
		}
		return new WireRenderPoint(corners);
	}
}

package dev.cubism.neoforge.compat.electroenergetics;

import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.george_vi.electroenergetics.simulation.infrastructure.ConnectionEntry;
import com.george_vi.electroenergetics.simulation.infrastructure.InfrastructureSavedData;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.Map;
import net.minecraft.core.SectionPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The wires that end on another face than they start on, as the face of their second node has them. */
public interface TurnedWires {
	Map<InWorldNodeConnection, ConnectionEntry> cubism$turned();

	/** A wire in the frame of its second node, or null on one face. It shares the cuts with the wire. */
	static @Nullable ConnectionEntry turned(InfrastructureSavedData data, InWorldNodeConnection wire, ConnectionEntry entry) {
		Vec3 first = WireFrame.place(data.level, wire.node1());
		Vec3 second = WireFrame.place(data.level, wire.node2());
		int[] m = first == null || second == null ? null : AcrossEdges.motion(data.level, first, second);
		if (m == null) {
			return null;
		}
		var points = entry.points.stream().map(point -> SeamInteraction.move(m, point)).toList();
		Vec3 start = SeamInteraction.move(m, entry.pos1);
		Vec3 end = SeamInteraction.move(m, entry.pos2);
		// Each of the two constructors makes the other box larger.
		AABB box = entry.isCatenary ? entry.bb : entry.dangerousBB;
		box = new AABB(SeamInteraction.move(m, box.getMinPosition()), SeamInteraction.move(m, box.getMaxPosition()));
		return entry.isCatenary ? new ConnectionEntry(start, end, points, entry.wireData, box, true, entry.cuts)
			: new ConnectionEntry(start, end, points, entry.wireData, box, entry.cuts);
	}

	static LongSet sections(ConnectionEntry entry) {
		LongSet sections = new LongOpenHashSet();
		entry.points.forEach(point -> sections.add(SectionPos.of(point).asLong()));
		return sections;
	}
}

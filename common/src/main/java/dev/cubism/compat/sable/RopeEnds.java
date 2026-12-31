package dev.cubism.compat.sable;

import java.util.Map;
import dev.ryanhcode.sable.api.physics.object.rope.RopeHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3dc;

/** What the ends of a rope are tied to. Sable keeps only the start. */
public interface RopeEnds {
	/** An end at a place of a ship, or of the world when the ship is null. */
	record End(Vector3dc location, @Nullable ServerSubLevel ship) {}

	Map<RopeHandle.AttachmentPoint, End> cubism$ends();
}

package dev.cubism.compat.sable;

import java.util.List;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import org.jetbrains.annotations.Nullable;

/** The constraints between ships, and between a ship and the world, of a physics engine. Sable keeps no list of them. */
public interface ShipLinks {
	/** A constraint. A body that is null is the world. */
	record Link(PhysicsConstraintHandle handle, @Nullable PhysicsPipelineBody a, @Nullable PhysicsPipelineBody b) {}

	/** The constraints that still hold. */
	List<Link> cubism$links();
}

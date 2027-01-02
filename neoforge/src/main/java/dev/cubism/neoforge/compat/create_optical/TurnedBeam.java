package dev.cubism.neoforge.compat.create_optical;

import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.seam.SeamInteraction;
import net.lpcamors.optical.blocks.optical_source.BeamHelper;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;

/** A beam as another face has it. */
public final class TurnedBeam {
	private TurnedBeam() {}

	public static BeamHelper.BeamProperties turn(BlockGetter level, Vec3i from, Vec3i to, BeamHelper.BeamProperties beam) {
		int[] m = beam == null ? null : AcrossEdges.motion(level, from, to);
		return m == null ? beam : new BeamHelper.BeamProperties(beam.intensity(), SeamInteraction.rotate(m, beam.direction()), beam.beamType(), beam.polarization(),
			beam.color(), beam.signal(), beam.spin(), beam.forceVisibility(), beam.forcePenetration(), beam.isDirty());
	}
}

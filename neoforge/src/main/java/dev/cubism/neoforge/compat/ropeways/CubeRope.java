package dev.cubism.neoforge.compat.ropeways;

import dev.cubism.cube.SeamLayout;
import dev.cubism.seam.SeamInteraction;
import net.liukrast.ropeways.world.level.ropeway.RopePath;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A rope that goes over more than one face, with its path in the frame of each. A cabin takes its heading from the last part
 * of the rope that did not go up or down. That part can be on the face before, where it says nothing about this one, so then
 * the heading comes from the part ahead. A cabin keeps its front when the rope turns back over a wheel that stands upright, so
 * it can move backward, and it goes on so over an edge.
 */
public final class CubeRope {
	private final SeamLayout layout;
	private final RopePath home;
	private final int homeFace;
	private final RopePath[] faces = new RopePath[6];
	private final double step;
	private final int[] face;
	private final Vec3[] front;
	private final boolean[] backward;

	CubeRope(SeamLayout layout, RopePath home, int homeFace) {
		this.layout = layout;
		this.home = home;
		this.homeFace = homeFace;
		this.faces[homeFace] = home;
		((CubePath) home).cubism$rope(this, homeFace);
		int count = Math.max(64, Mth.ceil(home.cycle() * 4.0));
		this.step = home.cycle() / count;
		this.face = new int[count];
		this.front = new Vec3[count];
		this.backward = new boolean[count];
		Vec3 last = null;
		for (int i = 0; i < count; i++) {
			this.face[i] = this.face(i * this.step);
			this.backward[i] = i > 0 && this.backward[i - 1];
			Vec3 way = this.face[i] < 0 ? null : this.way(this.face[i], i * this.step);
			if (way == null) {
				last = null;
				continue;
			}
			Vec3 front = this.backward[i] ? way.reverse() : way;
			if (last != null && this.face[i] == this.face[i - 1] && front.dot(last) < 0.0) {
				this.backward[i] = !this.backward[i];
				front = front.reverse();
			}
			this.front[i] = front;
			last = front;
		}
	}

	/** The face that the rope goes over there, or -1 outside of all. */
	int face(double s) {
		BlockPos block = BlockPos.containing(this.home.point(s));
		return this.layout.inRegion(block.getX(), block.getZ()) ? this.layout.faceIndexAt(SeamInteraction.owner(this.layout, block).getX()) : -1;
	}

	RopePath on(int face) {
		if (this.faces[face] == null) {
			this.faces[face] = RopePath.build(EdgeRopes.move(this.layout.motion(this.homeFace, face), ((CubePath) this.home).cubism$nodes()));
			((CubePath) this.faces[face]).cubism$rope(this, face);
		}
		return this.faces[face];
	}

	public @Nullable Vec3 heading(int face, double s) {
		int i = Math.min((int) (this.home.wrapS(s) / this.step), this.face.length - 1);
		Vec3 way = this.way(face, s);
		boolean turn = way != null && (this.face[i] == face && this.front[i] != null ? way.dot(this.front[i]) < 0.0 : this.backward[i]);
		return turn ? way.reverse() : way;
	}

	private @Nullable Vec3 way(int face, double s) {
		Vec3 behind = this.way(face, s, -1.0);
		return behind == null ? this.way(face, s, 1.0) : behind;
	}

	private @Nullable Vec3 way(int face, double s, double direction) {
		RopePath path = this.on(face);
		double at = s;
		while (Math.abs(at - s) <= path.cycle() && (at == s || this.face(at) == face)) {
			double window = RopePath.HEADING_WINDOW / Math.max(path.factorAt(at), 0.05F);
			Vec3 chord = path.point(at + window).subtract(path.point(at - window));
			double flat = chord.horizontalDistance();
			if (flat > 1.0E-6 && flat >= 0.25 * chord.length()) {
				return new Vec3(chord.x / flat, 0.0, chord.z / flat);
			}
			at += direction * window;
		}
		return null;
	}
}

package dev.cubism.neoforge.client.compat.create;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltPart;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import dev.cubism.CubismMod;
import dev.cubism.client.SeamClient;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import dev.cubism.seam.SeamInteraction;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.BakedModelBuilder;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import java.util.ArrayList;
import java.util.List;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3f;
import org.joml.Quaternionf;

/**
 * A belt in the cell on the diagonal. It is made of two halves, each as the face has it that the belt comes from or goes to.
 */
public final class EdgeBeltModel {
	private static final PartialModel IN = model("belt_bend_in");
	private static final PartialModel IN_BOTTOM = model("belt_bend_in_bottom");
	private static final PartialModel OUT = model("belt_bend_out");
	private static final PartialModel OUT_BOTTOM = model("belt_bend_out_bottom");

	private EdgeBeltModel() {}

	/** A half on the next face has the shade of that face. The light of Flywheel would take its top for a wall. */
	private static final RendererReloadCache<PartialModel, Model> UNSHADED = new RendererReloadCache<>(model -> new BakedModelBuilder(model.get())
		.materialFunc((type, shaded) -> SimpleMaterial.builderOf(ModelUtil.getMaterial(type, shaded)).cardinalLightingMode(CardinalLightingMode.OFF).build()).build());

	/**
	 * One side of a half: {@code facing} is the rotation on its face, {@code turn} the whole one about the middle of the cell,
	 * and {@code speed} that of the texture along it.
	 */
	public record Piece(PartialModel model, boolean bottom, boolean over, Quaternionf facing, Quaternionf turn, float speed) {}

	private static PartialModel model(String name) {
		return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, "block/create/" + name));
	}

	/** The models must be known before the resources load. */
	public static void init() {}

	/** What to draw for a segment that turns over an edge, else null. */
	public static @Nullable List<Piece> pieces(BeltBlockEntity belt) {
		Level level = belt.getLevel();
		BlockPos pos = belt.getBlockPos();
		BlockState state = belt.getBlockState();
		if (EdgeBelt.bend(level, pos, state) == null) {
			return null;
		}
		Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
		BeltPart part = state.getValue(BeltBlock.PART);
		List<Piece> pieces = new ArrayList<>();
		if (part != BeltPart.START) {
			boolean end = part == BeltPart.END;
			BlockPos last = EdgeBelt.next(level, pos, facing.getOpposite()).pos();
			half(pieces, belt, last, end ? BeltRenderer.getBeltPartial(false, false, true, false) : IN, end ? BeltRenderer.getBeltPartial(false, false, true, true) : IN_BOTTOM);
		}
		if (part != BeltPart.END) {
			boolean start = part == BeltPart.START;
			BlockPos next = EdgeBelt.next(level, pos, facing).pos();
			half(pieces, belt, next, start ? BeltRenderer.getBeltPartial(false, true, false, false) : OUT, start ? BeltRenderer.getBeltPartial(false, true, false, true) : OUT_BOTTOM);
		}
		return pieces;
	}

	private static void half(List<Piece> pieces, BeltBlockEntity belt, BlockPos beside, PartialModel top, PartialModel bottom) {
		Level level = belt.getLevel();
		BlockPos pos = belt.getBlockPos();
		Direction own = belt.getBlockState().getValue(BeltBlock.HORIZONTAL_FACING);
		Direction facing = EdgeBelt.facing(level, pos, own, beside);
		int[] there = AcrossEdges.motion(level, pos, beside);
		int[] back = AcrossEdges.motion(level, beside, pos);
		float speed = belt.getSpeed();
		if (there != null) {
			Direction axis = Direction.fromAxisAndDirection(own.getClockWise().getAxis(), Direction.AxisDirection.POSITIVE);
			speed *= SeamInteraction.rotate(there, axis).getAxisDirection().getStep();
		}
		// On the X axis the way that a belt moves for a speed is the other one.
		speed *= facing.getAxisDirection().getStep() * (facing.getAxis() == Direction.Axis.X ? -1 : 1);
		Quaternionf flat = new Quaternionf().rotationY(AngleHelper.horizontalAngle(facing) * Mth.DEG_TO_RAD);
		Quaternionf turn = new Quaternionf(flat);
		if (back != null) {
			turn.premul(SeamClient.motionRotation(back));
		}
		pieces.add(new Piece(top, false, back != null, flat, turn, speed));
		pieces.add(new Piece(bottom, true, back != null, flat, turn, speed));
	}

	public static Model shadedAsFace(Piece piece) {
		return piece.over ? UNSHADED.get(piece.model) : Models.partial(piece.model);
	}

	public static SpriteShiftEntry texture(BeltBlockEntity belt, Piece piece) {
		return BeltRenderer.getSpriteShiftEntry(belt.color.orElse(null), false, piece.bottom);
	}

	public static void draw(BeltBlockEntity belt, List<Piece> pieces, PoseStack pose, MultiBufferSource buffers, int light) {
		float time = AnimationTickHolder.getRenderTime(belt.getLevel());
		for (Piece piece : pieces) {
			SuperByteBuffer buffer = CachedBuffers.partial(piece.model, belt.getBlockState()).light(light);
			if (piece.speed != 0.0F || belt.color.isPresent()) {
				SpriteShiftEntry texture = texture(belt, piece);
				double scroll = Mth.positiveModulo(piece.speed * time / (31.5 * 16.0) + (piece.bottom ? 0.5 : 0.0), 1.0);
				buffer.shiftUVScrolling(texture, (float) scroll * 0.5F * (texture.getTarget().getV1() - texture.getTarget().getV0()));
			}
			pose.pushPose();
			Matrix3f normal = new Matrix3f(pose.last().normal());
			pose.rotateAround(piece.turn, 0.5F, 0.5F, 0.5F);
			// The shade comes from the normals, and must be that of the next face.
			pose.last().normal().set(normal.rotate(piece.facing));
			buffer.renderInto(pose, buffers.getBuffer(RenderType.solid()));
			pose.popPose();
		}
	}
}

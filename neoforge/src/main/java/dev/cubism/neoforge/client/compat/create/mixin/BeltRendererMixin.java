package dev.cubism.neoforge.client.compat.create.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import dev.cubism.neoforge.client.compat.create.EdgeBeltModel;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.create.CubeTracks;
import dev.cubism.neoforge.compat.create.EdgeBelt;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** A belt over an edge draws from its controller, in the frame of the face of that. */
@Mixin(BeltRenderer.class)
public abstract class BeltRendererMixin {
	@Unique
	private EdgeBelt.Path cubism$path;
	@Unique
	private float cubism$offset;
	@Unique
	private Vec3 cubism$place;
	@Unique
	private Quaternionf cubism$turn;

	@WrapOperation(method = "renderSafe(Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;II)V",
		at = @At(value = "FIELD", target = "Lnet/createmod/catnip/data/Iterate;trueAndFalse:[Z"))
	private boolean[] cubism$bentModel(Operation<boolean[]> original, BeltBlockEntity belt, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		List<EdgeBeltModel.Piece> pieces = EdgeBeltModel.pieces(belt);
		if (pieces == null) {
			return original.call();
		}
		EdgeBeltModel.draw(belt, pieces, pose, buffers, light);
		return new boolean[0];
	}

	@WrapMethod(method = "renderItem")
	private void cubism$itemOverEdge(BeltBlockEntity belt, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light, int overlay, Direction facing,
		Vec3i way, BeltSlope slope, int verticality, boolean slopeAlongX, boolean onContraption, TransportedItemStack stack, Vec3 startOffset, Operation<Void> original) {
		EdgeBelt.Path path = EdgeBelt.path(belt);
		if (path == null) {
			original.call(belt, partialTicks, pose, buffers, light, overlay, facing, way, slope, verticality, slopeAlongX, onContraption, stack, startOffset);
			return;
		}
		// The item draws where it would be on a straight belt, and that place moves to the real one.
		float offset = belt.getSpeed() == 0.0F ? stack.beltPosition : Mth.lerp(partialTicks, stack.prevBeltPosition, stack.beltPosition);
		EdgeBelt.Lying lying = EdgeBelt.lying(path, offset);
		Vec3 along = Vec3.atLowerCornerOf(way);
		Vec3 place = along.scale(lying.along()).add(0.0, lying.up() + 0.5 - startOffset.y, 0.0);
		this.cubism$turn = new Quaternionf().rotationAxis((float) lying.angle(), new Vector3f(way.getZ(), 0.0F, -way.getX()));
		this.cubism$path = path;
		this.cubism$offset = offset;
		this.cubism$place = Vec3.atLowerCornerOf(belt.getBlockPos()).add(startOffset).add(place);
		pose.pushPose();
		pose.translate(place.x, place.y, place.z);
		pose.mulPose(this.cubism$turn);
		pose.translate(-along.x * offset, 0.0, -along.z * offset);
		original.call(belt, partialTicks, pose, buffers, light, overlay, facing, way, slope, verticality, slopeAlongX, onContraption, stack, startOffset);
		pose.popPose();
		this.cubism$path = null;
	}

	/** The items of a belt on another face than the camera, bent or not, were out of its view where they are stored. */
	@WrapOperation(method = "renderItem", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltRenderer;shouldCullItem(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/level/Level;)Z"))
	private boolean cubism$cullWhereSeen(BeltRenderer renderer, Vec3 place, Level level, Operation<Boolean> original) {
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
		return original.call(renderer, CubeTracks.shown(AcrossEdges.layout(level), this.cubism$path == null ? place : this.cubism$place, camera), level);
	}

	@WrapOperation(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private double cubism$distanceWhereSeen(Vec3 eye, Vec3 place, Operation<Double> original) {
		return original.call(eye, CubeTracks.shown(AcrossEdges.layout(Minecraft.getInstance().level), this.cubism$path == null ? place : this.cubism$place, eye));
	}

	@WrapOperation(method = "renderItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private int cubism$lightOfCell(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		return original.call(level, this.cubism$path == null ? pos : this.cubism$path.at(Mth.floor(this.cubism$offset)).pos());
	}

	/** An upright item turns to the camera about the up of the belt under it. */
	@WrapOperation(method = "renderItem", at = @At(value = "INVOKE", target = "Lcom/simibubi/create/content/kinetics/belt/BeltHelper;getVectorForOffset(Lcom/simibubi/create/content/kinetics/belt/BeltBlockEntity;F)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 cubism$uprightOverEdge(BeltBlockEntity belt, float offset, Operation<Vec3> original) {
		if (this.cubism$path == null) {
			return original.call(belt, offset);
		}
		Vec3 camera = CubeTracks.shown(AcrossEdges.layout(belt.getLevel()), Minecraft.getInstance().gameRenderer.getMainCamera().getPosition(), this.cubism$place);
		Vector3f way = this.cubism$turn.transformInverse(this.cubism$place.subtract(camera).toVector3f());
		return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().add(way.x, way.y, way.z);
	}
}

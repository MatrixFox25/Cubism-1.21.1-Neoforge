package dev.cubism.neoforge.client.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.client.WireRenderer;
import com.george_vi.electroenergetics.content.railway_electrification.catenary.CatenaryConnection;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNode;
import com.george_vi.electroenergetics.foundation.nodes.InWorldNodeConnection;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cubism.client.render.FaceLightmaps;
import dev.cubism.neoforge.client.compat.electroenergetics.WirePose;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.electroenergetics.WireFrame;
import dev.cubism.seam.SeamInteraction;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * All wires are drawn in one pass about the camera. Each is drawn here in the frame of its first node, and the pose is
 * turned to where that face shows.
 */
@Mixin(WireRenderer.class)
public abstract class WireRendererMixin {
	@Unique
	private static InWorldNodeConnection cubism$wire;
	@Unique
	private static CatenaryConnection cubism$catenary;

	/** Flywheel draws a wire once at its stored place, which nobody sees from another face. */
	@ModifyExpressionValue(method = {"addConnection", "addCatenary", "recreateVisuals"}, at = @At(value = "INVOKE", target = "Lnet/createmod/catnip/config/ConfigBase$ConfigBool;get()Ljava/lang/Object;"))
	private static Object cubism$notWithFlywheel(Object disabled) {
		return WirePose.onCube() ? Boolean.TRUE : disabled;
	}

	@ModifyExpressionValue(method = "render", at = @At(value = "INVOKE", target = "Ldev/engine_room/flywheel/api/visualization/VisualizationManager;supportsVisualization(Lnet/minecraft/world/level/LevelAccessor;)Z"))
	private static boolean cubism$notWithFlywheel(boolean supported) {
		return supported && !WirePose.onCube();
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNodeConnection;node1()Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;"))
	private static InWorldNode cubism$frameOfWire(InWorldNodeConnection wire, Operation<InWorldNode> original, @Local(argsOnly = true) PoseStack pose) {
		cubism$wire = wire;
		WirePose.enter(pose, WireFrame.place(Minecraft.getInstance().level, wire.node1()));
		return original.call(wire);
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 0, target = "Lcom/george_vi/electroenergetics/content/railway_electrification/catenary/CatenaryConnection;pos1()Lnet/minecraft/core/BlockPos;"))
	private static BlockPos cubism$frameOfCatenary(CatenaryConnection catenary, Operation<BlockPos> original, @Local(argsOnly = true) PoseStack pose) {
		cubism$catenary = catenary;
		WirePose.enter(pose, Vec3.atCenterOf(catenary.pos1()));
		return original.call(catenary);
	}

	/** After the last wire come the links between wires, of all faces. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/Map;entrySet()Ljava/util/Set;"))
	private static Set<?> cubism$afterWires(Map<?, ?> links, Operation<Set<?>> original, @Local(argsOnly = true) PoseStack pose) {
		WirePose.leave(pose);
		return original.call(links);
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
	private static boolean cubism$linkWhereSeen(List<Object> ends, Object end, Operation<Boolean> original) {
		return original.call(ends, WirePose.seen((Vec3) end));
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/nodes/InWorldNode;getPosition(Lnet/minecraft/world/level/Level;F)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$endAcrossEdge(InWorldNode node, Level level, float partialTicks, Operation<Vec3> original) {
		return WireFrame.shown(level, original.call(node, level, partialTicks), cubism$wire.node1());
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;getCenter()Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$unknownEndAcrossEdge(BlockPos node, Operation<Vec3> original) {
		return WireFrame.shown(Minecraft.getInstance().level, original.call(node), cubism$wire.node1());
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;atCenterOf(Lnet/minecraft/core/Vec3i;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$holderAcrossEdge(Vec3i holder, Operation<Vec3> original) {
		return AcrossEdges.shown(Minecraft.getInstance().level, original.call(holder), Vec3.atCenterOf(cubism$catenary.pos1()));
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;encapsulatingFullBlocks(Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/phys/AABB;"))
	private static AABB cubism$boxAcrossEdge(BlockPos first, BlockPos second, Operation<AABB> original) {
		return original.call(first, AcrossEdges.shown(Minecraft.getInstance().level, second, first));
	}

	/** The wires of a catenary start at the bottom and the top of the holders, which are other ways on the next face. */
	@WrapOperation(method = "render", at = {
		@At(value = "INVOKE", ordinal = 1, target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"),
		@At(value = "INVOKE", ordinal = 3, target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;")
	})
	private static Vec3 cubism$topAcrossEdge(Vec3 middle, double x, double y, double z, Operation<Vec3> original) {
		int[] m = AcrossEdges.motion(Minecraft.getInstance().level, cubism$catenary.pos2(), cubism$catenary.pos1());
		return m == null ? original.call(middle, x, y, z) : middle.add(SeamInteraction.rotate(m, new Vec3(x, y, z)));
	}

	@WrapOperation(method = {"render", "renderWire"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;distanceTo(Lnet/minecraft/world/phys/Vec3;)D"))
	private static double cubism$distanceFromCamera(Vec3 point, Vec3 to, Operation<Double> original) {
		return original.call(point, WirePose.camera(to));
	}

	@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/george_vi/electroenergetics/foundation/QuadraticWireHelper;cablePoints(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;FLnet/minecraft/world/phys/Vec3;)Ljava/util/List;"))
	private static List<Vec3> cubism$detailFromCamera(Vec3 first, Vec3 second, float sag, Vec3 camera, Operation<List<Vec3>> original) {
		return original.call(first, second, sag, WirePose.camera(camera));
	}

	@WrapOperation(method = {"render", "renderWire"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/culling/Frustum;isVisible(Lnet/minecraft/world/phys/AABB;)Z"))
	private static boolean cubism$visibleWhereSeen(Frustum frustum, AABB box, Operation<Boolean> original) {
		return original.call(frustum, new AABB(WirePose.seen(box.getMinPosition()), WirePose.seen(box.getMaxPosition())));
	}

	@WrapOperation(method = {"render", "renderWire", "renderBird"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;getLightColor(Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;)I"))
	private static int cubism$lightOfFace(BlockAndTintGetter level, BlockPos pos, Operation<Integer> original) {
		return FaceLightmaps.tag(original.call(level, pos), pos);
	}
}

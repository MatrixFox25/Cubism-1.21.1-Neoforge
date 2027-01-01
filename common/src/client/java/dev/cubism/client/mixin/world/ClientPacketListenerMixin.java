package dev.cubism.client.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.CrossingCarts;
import dev.cubism.client.CubeFlight;
import dev.cubism.client.debug.LoadTraceClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.debug.LoadTrace;
import dev.cubism.seam.SeamCrossing;
import dev.cubism.seam.SeamInteraction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An entity that crosses an edge comes as a teleport to another face region. Vanilla eases it there over three ticks,
 * on a line through the void between the regions. It moves into the new region at once instead, where the face motion
 * puts it, and eases the rest of the way. A longer way, as an enderman teleports, has no place to ease from: the entity
 * showed in the sky between the faces for two ticks. It goes to its new place at once.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	@Inject(method = "handleLogin", at = @At("TAIL"))
	private void cubism$traceLogin(CallbackInfo ci) {
		LoadTrace.event("client: login packet handled");
	}

	/** Vanilla runs the handler again on the main thread. The first run, on the network thread, does not reach the end. */
	@Inject(method = "handleLevelChunkWithLight", at = @At("TAIL"))
	private void cubism$countChunk(CallbackInfo ci) {
		LoadTraceClient.CHUNK_PACKETS.incrementAndGet();
	}

	/** A seam crossing moves the entity less than this far from where the face motion puts it, in blocks. */
	@Unique private static final double MAX_CROSSING_JUMP = 8.0;
	/** The most ticks a crossing cart takes to catch up with the server, so that a slow cart does not trail far behind. */
	@Unique private static final int MAX_CATCH_UP_STEPS = 8;

	@WrapOperation(method = {"handleTeleportEntity", "handleMoveEntity"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;lerpTo(DDDFFI)V"))
	private void cubism$carryAcross(Entity entity, double x, double y, double z, float yRot, float xRot, int steps, Operation<Void> original) {
		SeamLayout layout = SeamLayout.of(entity.level());
		Vec3 before = entity.position();
		int from = layout == null ? -1 : SeamInteraction.regionFace(layout, before.x, before.z);
		int to = layout == null ? -1 : SeamInteraction.regionFace(layout, x, z);
		if (from >= 0 && to >= 0 && from != to) {
			int[] m = layout.motion(from, to);
			Vec3 turned = SeamCrossing.turnedFeet(m, entity, before);
			Vec3 old = new Vec3(entity.xo, entity.yo, entity.zo);
			if (turned.distanceToSqr(x, y, z) < MAX_CROSSING_JUMP * MAX_CROSSING_JUMP && old.distanceToSqr(before) < MAX_CROSSING_JUMP * MAX_CROSSING_JUMP) {
				// The server turns the look of a rider, but the client ignores the look the server sends a player who rides.
				LocalPlayer player = Minecraft.getInstance().player;
				if (player != null && entity.hasIndirectPassenger(player)) {
					CubeFlight.carriedAcross(player, from, to, before.y + entity.getBbHeight() / 2.0);
				}
				cubism$place(entity, turned, SeamCrossing.turnedFeet(m, entity, old), SeamCrossing.turnedFeet(m, entity, new Vec3(entity.xOld, entity.yOld, entity.zOld)), yRot, xRot);
				entity.setDeltaMovement(SeamInteraction.rotate(m, entity.getDeltaMovement()));
				if (entity instanceof AbstractMinecart cart) {
					CrossingCarts.easing(cart, cubism$turnedRail(m, cart, before));
					// The client draws a cart about four ticks behind the server, and vanilla eases to the place of the crossing
					// sooner: the cart sped up over the edge, coasted on at that speed, then crawled until the next update. It
					// eases there at the speed it had. The lerp of a cart adds two steps of its own.
					double step = before.distanceTo(old);
					if (step >= 1.0E-3) {
						steps = Mth.clamp((int) Math.round(turned.distanceTo(new Vec3(x, y, z)) / step), steps, MAX_CATCH_UP_STEPS) - 2;
					}
				}
			} else {
				Vec3 there = new Vec3(x, y, z);
				cubism$place(entity, there, there, there, yRot, xRot);
			}
		}
		original.call(entity, x, y, z, yRot, xRot, steps);
	}

	@Unique
	private static void cubism$place(Entity entity, Vec3 position, Vec3 last, Vec3 drawn, float yRot, float xRot) {
		float turn = Mth.wrapDegrees(yRot - entity.getYRot());
		entity.setPos(position);
		entity.xo = last.x;
		entity.yo = last.y;
		entity.zo = last.z;
		entity.xOld = drawn.x;
		entity.yOld = drawn.y;
		entity.zOld = drawn.z;
		entity.setYRot(yRot);
		entity.yRotO = yRot;
		entity.setXRot(xRot);
		entity.xRotO = xRot;
		if (entity instanceof LivingEntity living) {
			living.yBodyRot += turn;
			living.yBodyRotO += turn;
			living.yHeadRot += turn;
			living.yHeadRotO += turn;
		}
	}

	/**
	 * The way along the rail that a cart left, turned into the new region, or null. The cart stands still for a few
	 * ticks after a crossing while the client waits for the server, and without a way it drew flat.
	 */
	@Unique
	private static @Nullable Vec3 cubism$turnedRail(int[] m, AbstractMinecart cart, Vec3 before) {
		// The way of vanilla, from the front to the back, but by the shape: a point 0.3 blocks along can be past the rail.
		BlockPos pos = BlockPos.containing(before);
		BlockState below = cart.level().getBlockState(pos.below());
		BlockState state = below.is(BlockTags.RAILS) ? below : cart.level().getBlockState(pos);
		if (!(state.getBlock() instanceof BaseRailBlock rail)) {
			return null;
		}
		return SeamInteraction.rotate(m, SeamCrossing.railWay(state.getValue(rail.getShapeProperty())));
	}
}

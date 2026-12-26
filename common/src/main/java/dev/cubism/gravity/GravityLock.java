package dev.cubism.gravity;

import dev.cubism.CubismMod;
import dev.cubism.cube.SeamLayout;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.phys.Vec3;


/**
 * Steadfast keeps an entity in the region of the face it stands on: it does not cross a diagonal, so its down stays
 * the down of that face. Past the diagonal the collision of the region reads the turned blocks of the next face (see
 * {@code BlockCollisionsMixin}), so the entity walks on that rock as on a wall, under the vanilla pull.
 */
public final class GravityLock {
	public static Holder<MobEffect> STEADFAST;
	public static Holder<Potion> STEADFAST_POTION;
	public static Holder<Potion> LONG_STEADFAST_POTION;

	private GravityLock() {}

	public static void registerEffects() {
		STEADFAST = Registry.registerForHolder(BuiltInRegistries.MOB_EFFECT, id("steadfast"), new MobEffect(MobEffectCategory.BENEFICIAL, 0x9A5CC6) {});
	}

	public static void registerPotions() {
		STEADFAST_POTION = Registry.registerForHolder(BuiltInRegistries.POTION, id("steadfast"), new Potion("steadfast", new MobEffectInstance(STEADFAST, 3600)));
		LONG_STEADFAST_POTION = Registry.registerForHolder(
			BuiltInRegistries.POTION, id("long_steadfast"), new Potion("steadfast", new MobEffectInstance(STEADFAST, 9600))
		);
	}

	private static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, path);
	}

	/** True while the down of the entity stays with its face region. Elytra flight ignores the lock. */
	public static boolean locked(Entity entity) {
		return entity instanceof LivingEntity living && living.hasEffect(STEADFAST) && !living.isFallFlying();
	}

	/**
	 * The face that a level 1 to 6 of the effect forces, or -1. The level names the face in the order of
	 * {@link Direction#from3DDataValue}: down, up, north, south, west, east. So {@code /effect give @s cubism:steadfast
	 * 30 2} keeps a player on the up face, wherever it is. Level 0 keeps the face the entity is on.
	 */
	public static int forcedFace(Entity entity) {
		if (!locked(entity)) {
			return -1;
		}
		int amplifier = ((LivingEntity) entity).getEffect(STEADFAST).getAmplifier();
		return amplifier < 1 || amplifier > 6 ? -1 : SeamLayout.indexOf(Direction.from3DDataValue(amplifier - 1));
	}

	/**
	 * The face whose down a locked entity keeps, or -1 without a lock: the forced face, else the face region it is in.
	 * In space it is the face that the entity left for space, or for a lock that started in space, the face under it.
	 */
	public static int lockFace(SeamLayout layout, Entity entity) {
		if (!locked(entity)) {
			return -1;
		}
		int forced = forcedFace(entity);
		if (forced >= 0) {
			return forced;
		}
		int region = layout.regionAt(Mth.floor(entity.getX()), Mth.floor(entity.getZ()));
		if (region != SeamLayout.SPACE) {
			return region;
		}
		int left = ((GravityEntityAccess) entity).cubism$spaceFace();
		if (left < 0) {
			Vec3 p = layout.cubeOffset(region, entity.getX(), entity.getY(), entity.getZ());
			left = layout.ownerFace(Mth.floor(p.x), Mth.floor(p.y) + layout.centerY, Mth.floor(p.z));
			((GravityEntityAccess) entity).cubism$setSpaceFace(left);
		}
		return left;
	}

	/**
	 * True when a locked entity below the bottom of the world must not fall out of it. Past a diagonal a locked fall runs
	 * along the side of the next face, and the storage ends at the top of the inner bedrock, so the fall leaves the
	 * storage halfway down that face. It goes on there, and collision still reads the blocks of the faces it passes
	 * (see {@code BlockCollisionsMixin}). Only inside the inner bedrock cube, the core, does the void still kill.
	 */
	public static boolean fallsOn(Entity entity) {
		SeamLayout layout = locked(entity) ? SeamLayout.of(entity.level()) : null;
		if (layout == null) {
			return false;
		}
		// The strip of the position, not its region: a fall that drifts out past the region in z is still the same face.
		int face = layout.faceIndexAt(Mth.floor(entity.getX()));
		double cx = Math.abs(entity.getX() - layout.offsetX(face) - 0.5);
		double cy = Math.abs(entity.getY() - layout.centerY - 0.5);
		double cz = Math.abs(entity.getZ() - 0.5);
		return Math.max(cx, Math.max(cy, cz)) > layout.innerBedrockRadius;
	}
}

package dev.cubism.worldgen.structure;

import com.mojang.datafixers.util.Either;
import dev.cubism.CubismMod;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/**
 * Tells how a structure is laid out. Many mods have a structure type of their own that does what the jigsaw structure of
 * vanilla does. Such a structure must fold over an edge like a village, so it is known by its fields: it holds the
 * template pool that it starts from, and the heightmap that it stands on.
 */
public final class StructureKinds {
	private static final Kind OTHER = new Kind(false, null);
	private static final Map<Structure, Kind> KINDS = Collections.synchronizedMap(new WeakHashMap<>());
	/** How deep the search goes into the objects of a mod, such as a record with the settings of its structure. */
	private static final int MAX_DEPTH = 3;

	private record Kind(boolean jigsaw, Heightmap.Types ground) {
		Kind and(Kind other) {
			return new Kind(this.jigsaw || other.jigsaw, this.ground != null ? this.ground : other.ground);
		}
	}

	private StructureKinds() {}

	/** Whether the structure is laid out from template pools, by vanilla or by a mod. */
	public static boolean isJigsaw(Structure structure) {
		return structure.type() == StructureType.JIGSAW || kind(structure).jigsaw;
	}

	/** The heightmap that the start of a jigsaw structure stands on. Its start height is then a distance above the ground. */
	public static Optional<Heightmap.Types> ground(Structure structure) {
		Kind kind = kind(structure);
		return kind.jigsaw ? Optional.ofNullable(kind.ground) : Optional.empty();
	}

	private static Kind kind(Structure structure) {
		return KINDS.computeIfAbsent(structure, key -> inspect(key, 0));
	}

	private static Kind inspect(Object object, int depth) {
		Kind kind = OTHER;
		for (Class<?> type = object.getClass(); type != null && type != Object.class && type != Structure.class; type = type.getSuperclass()) {
			for (Field field : type.getDeclaredFields()) {
				if (Modifier.isStatic(field.getModifiers()) || field.getType().isPrimitive()) {
					continue;
				}
				try {
					field.setAccessible(true);
					kind = kind.and(ofValue(field.get(object), depth));
				} catch (ReflectiveOperationException | RuntimeException e) {
					CubismMod.LOGGER.debug("Cannot read {} to tell how its structure is laid out", field, e);
				}
			}
		}
		return kind;
	}

	private static Kind ofValue(Object value, int depth) {
		return switch (value) {
			case null -> OTHER;
			case Heightmap.Types ground -> new Kind(false, ground);
			case Optional<?> optional -> optional.map(inner -> ofValue(inner, depth)).orElse(OTHER);
			case Either<?, ?> either -> either.map(left -> ofValue(left, depth), right -> ofValue(right, depth));
			case StructureTemplatePool pool -> new Kind(true, null);
			case Holder<?> holder -> holder.isBound() ? ofValue(holder.value(), depth) : OTHER;
			// A structure around another one, and the settings that a mod keeps in a record.
			case Structure inner -> depth < MAX_DEPTH ? inspect(inner, depth + 1) : OTHER;
			case Record settings when !settings.getClass().getName().startsWith("net.minecraft.") -> depth < MAX_DEPTH ? inspect(settings, depth + 1) : OTHER;
			default -> OTHER;
		};
	}
}

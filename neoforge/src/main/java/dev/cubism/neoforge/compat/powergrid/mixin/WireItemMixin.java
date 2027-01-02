package dev.cubism.neoforge.compat.powergrid.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.neoforge.compat.create.AcrossEdges;
import dev.cubism.neoforge.compat.powergrid.EdgeWires;
import java.util.List;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntity;
import org.patryk3211.powergrid.electricity.wire.BlockWireEntityEndpoint;
import org.patryk3211.powergrid.electricity.wire.IWireEndpoint;
import org.patryk3211.powergrid.electricity.wire.WireItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A wire along blocks finds its way in the frame of the face that it starts on. */
@Mixin(WireItem.class)
public abstract class WireItemMixin {
	@WrapOperation(method = "connect", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/IWireEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$targetAcrossEdge(IWireEndpoint target, Level level, Operation<Vec3> original, @Local(name = "lastPoint") Vec3 start) {
		return AcrossEdges.shown(level, original.call(target, level), start);
	}

	@WrapOperation(method = "mergeWires", at = @At(value = "INVOKE", ordinal = 1, target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEntityEndpoint;getExactPosition(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/phys/Vec3;"))
	private static Vec3 cubism$otherWireAcrossEdge(BlockWireEntityEndpoint target, Level level, Operation<Vec3> original, @Local(name = "lastPoint") Vec3 start) {
		return AcrossEdges.shown(level, original.call(target, level), start);
	}

	@WrapOperation(method = "mergeWires", at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEntity;extend(Ljava/util/List;IZ)V"))
	private static void cubism$wayInFrameOfWire(BlockWireEntity wire, List<BlockWireEntity.Point> way, int items, boolean notify, Operation<Void> original, @Local(name = "lastPoint") Vec3 start) {
		original.call(wire, EdgeWires.turned(wire.level(), way, start, wire.position()), items, notify);
	}

	@WrapOperation(method = "mergeWires", at = @At(value = "INVOKE", target = "Lorg/patryk3211/powergrid/electricity/wire/BlockWireEntity;extend(Ljava/util/List;I)V"))
	private static void cubism$otherWireInFrameOfWire(BlockWireEntity wire, List<BlockWireEntity.Point> points, int items, Operation<Void> original,
		@Local(name = "sourceEntity") BlockWireEntity source) {
		original.call(wire, EdgeWires.turned(wire.level(), points, source.position(), wire.position()), items);
	}
}

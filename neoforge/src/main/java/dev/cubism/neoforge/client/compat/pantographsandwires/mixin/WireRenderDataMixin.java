package dev.cubism.neoforge.client.compat.pantographsandwires.mixin;

import de.mrjulsen.wires.decoration.WireDecorationData;
import de.mrjulsen.wires.render.WireRenderData;
import de.mrjulsen.wires.render.WireRenderPoint;
import de.mrjulsen.wires.render.WireSegmentRenderData;
import dev.cubism.neoforge.client.compat.pantographsandwires.WireSections;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.SectionPos;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = WireRenderData.class, remap = false)
public abstract class WireRenderDataMixin {
	@Shadow @Final private WireRenderPoint[] points;

	@Inject(method = "splitInChunkSections", at = @At("HEAD"), cancellable = true)
	private void cubism$onEachFace(TreeMap<Double, WireDecorationData> decorations, CallbackInfoReturnable<Map<SectionPos, WireSegmentRenderData>> cir) {
		Map<SectionPos, WireSegmentRenderData> sections = WireSections.split(this.points, decorations);
		if (sections != null) {
			cir.setReturnValue(sections);
		}
	}
}

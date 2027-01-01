package dev.cubism.neoforge.clientmixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.cubism.client.render.CubeShade;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.neoforged.neoforge.client.model.lighting.QuadLighter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The experimental light pipeline of NeoForge replaces the methods of the vanilla renderer that BlockModelLighterMixin and
 * AmbientOcclusionFaceMixin shade, so a top and a side face that meet over an edge kept their different shades. Its flat
 * and its smooth lighting both read the shade here.
 */
@Mixin(QuadLighter.class)
public abstract class QuadLighterMixin {
	@Shadow
	private BlockPos pos;

	@WrapOperation(method = "computeLightingForQuad([IZ)V",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/BlockAndTintGetter;getShade(FFFZ)F"))
	private float cubism$shadeOverEdge(BlockAndTintGetter level, float x, float y, float z, boolean shade, Operation<Float> original) {
		float vanilla = original.call(level, x, y, z, shade);
		return shade ? CubeShade.at(level, this.pos, x, y, z, vanilla) : vanilla;
	}
}

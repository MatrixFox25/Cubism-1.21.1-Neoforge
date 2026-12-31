package dev.cubism.compat.sable.mixin;

import java.util.ArrayList;
import java.util.List;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.compat.sable.AcrossSeams;
import dev.cubism.compat.sable.ShipLinks;
import dev.cubism.compat.sable.ShipTerrain;
import dev.ryanhcode.sable.api.physics.PhysicsPipelineBody;
import dev.ryanhcode.sable.api.physics.constraint.PhysicsConstraintHandle;
import dev.ryanhcode.sable.physics.impl.rapier.RapierPhysicsPipeline;
import dev.ryanhcode.sable.util.LevelAccelerator;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunkSection;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = RapierPhysicsPipeline.class, remap = false)
public abstract class RapierPhysicsPipelineMixin implements ShipLinks {
	@Shadow @Final private ServerLevel level;
	@Shadow @Final private LevelAccelerator accelerator;

	@Unique private final List<Link> cubism$links = new ArrayList<>();

	@Override
	public List<Link> cubism$links() {
		this.cubism$links.removeIf(link -> link.a() != null && link.a().isRemoved() || link.b() != null && link.b().isRemoved() || !link.handle().isValid());
		return this.cubism$links;
	}

	@ModifyReturnValue(method = "addConstraint", at = @At("RETURN"))
	private PhysicsConstraintHandle cubism$noteLink(
		@Nullable PhysicsConstraintHandle handle, @Local(argsOnly = true, ordinal = 0) PhysicsPipelineBody a, @Local(argsOnly = true, ordinal = 1) PhysicsPipelineBody b
	) {
		if (handle != null) {
			// Some blocks make a new constraint every tick, so the ones that are gone leave here too.
			this.cubism$links().add(new Link(handle, a, b));
		}
		return handle;
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void cubism$groundAcrossSeams(ServerLevel level, CallbackInfo ci) {
		((AcrossSeams) this.accelerator).cubism$readAcrossSeams(level);
	}

	@WrapMethod(method = "handleChunkSectionAddition")
	private void cubism$noteSection(LevelChunkSection section, int x, int y, int z, boolean uploadDataIfGlobal, Operation<Void> original) {
		ShipTerrain.upload(this.level, SectionPos.of(x, y, z), () -> original.call(section, x, y, z, uploadDataIfGlobal));
	}

	@WrapOperation(method = "handleChunkSectionAddition", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunkSection;hasOnlyAir()Z"))
	private boolean cubism$clearedAir(
		LevelChunkSection section, Operation<Boolean> original,
		@Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 1) int y, @Local(argsOnly = true, ordinal = 2) int z
	) {
		return original.call(section) && !ShipTerrain.acrossSeam(this.level, x, y, z);
	}
}

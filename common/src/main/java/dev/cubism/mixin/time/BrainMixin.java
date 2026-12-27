package dev.cubism.mixin.time;

import dev.cubism.time.CubeTime;
import net.minecraft.world.entity.ai.Brain;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Villagers work, meet and sleep by the time of their own face. */
@Mixin(Brain.class)
public abstract class BrainMixin {
	@ModifyVariable(method = "updateActivityFromSchedule", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private long cubism$localSchedule(long dayTime) {
		return CubeTime.scheduleTime(dayTime);
	}
}

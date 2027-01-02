package dev.cubism.neoforge.compat.electroenergetics.mixin;

import com.george_vi.electroenergetics.simulation.infrastructure.ConnectionEntry;
import com.george_vi.electroenergetics.simulation.infrastructure.WireElectrocutionModule;
import com.george_vi.electroenergetics.simulation.infrastructure.WireSimulationState;
import dev.cubism.neoforge.compat.electroenergetics.TurnedWires;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A wire is as dangerous on the next face as it is on its own. */
@Mixin(WireElectrocutionModule.class)
public abstract class WireElectrocutionModuleMixin {
	@Shadow(remap = false)
	@Final
	WireSimulationState wireSimulationState;

	@Inject(method = "finishSimulation", at = @At("RETURN"))
	private void cubism$dangerOnNextFace(CallbackInfo ci) {
		((TurnedWires) this.wireSimulationState).cubism$turned().forEach((wire, turned) -> {
			ConnectionEntry entry = this.wireSimulationState.getConnection(wire);
			if (entry != null) {
				turned.dangerousDistanceSqr = entry.dangerousDistanceSqr;
				turned.isOvervolted = entry.isOvervolted;
			}
		});
	}
}

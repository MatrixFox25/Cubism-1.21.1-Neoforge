package dev.cubism.mixin.loot;

import dev.cubism.loot.ExtraItemSources;
import net.minecraft.world.entity.npc.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A wandering trader in a world with extra item sources has an echo shard, one more common and one more uncommon trade, from sets of their own. */
@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void cubism$addExtraItemTrades(CallbackInfo ci) {
		WanderingTrader self = (WanderingTrader) (Object) this;
		ExtraItemSources.addTradeSet(self, "wandering_trader/common");
		ExtraItemSources.addTradeSet(self, "wandering_trader/uncommon");
		ExtraItemSources.addTradeSet(self, "wandering_trader/echo_shard");
	}
}

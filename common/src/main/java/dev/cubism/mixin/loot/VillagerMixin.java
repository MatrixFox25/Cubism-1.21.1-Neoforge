package dev.cubism.mixin.loot;

import dev.cubism.gravity.GravityLock;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An armorer of level 2 always adds the heavy upgrade template, in every world, because the heavy boots have no other
 * recipe. A trade event would only put it in the pool that the villager draws from.
 */
@Mixin(Villager.class)
public abstract class VillagerMixin {
	@Inject(method = "updateTrades", at = @At("TAIL"))
	private void cubism$addHeavyUpgrade(CallbackInfo ci) {
		Villager villager = (Villager) (Object) this;
		if (villager.getVillagerData().getProfession() == VillagerProfession.ARMORER && villager.getVillagerData().getLevel() == 2) {
			villager.getOffers().add(new MerchantOffer(
				new ItemCost(Items.EMERALD, 16), new ItemStack(GravityLock.HEAVY_UPGRADE_TEMPLATE), 1, 15, 0.05F));
		}
	}
}

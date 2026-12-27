package dev.cubism.loot;

import com.mojang.serialization.MapCodec;
import dev.cubism.CubismMod;
import dev.cubism.worldgen.CubeSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;

/**
 * The trades, gifts and drops that give a finite cube the items that its structures may not generate. The setting
 * belongs to the overworld generator, so every dimension reads it there. Trades are data only since 26.1, so here they
 * are a table with the numbers of the files in {@code data/cubism/villager_trade}.
 */
public final class ExtraItemSources {
	/** The common sherds that a wandering trader draws from. */
	private static final List<Item> SHERDS = List.of(
		Items.PRIZE_POTTERY_SHERD, Items.ARCHER_POTTERY_SHERD, Items.MINER_POTTERY_SHERD, Items.SKULL_POTTERY_SHERD, Items.ARMS_UP_POTTERY_SHERD,
		Items.BREWER_POTTERY_SHERD, Items.MOURNER_POTTERY_SHERD, Items.PLENTY_POTTERY_SHERD, Items.EXPLORER_POTTERY_SHERD, Items.BLADE_POTTERY_SHERD,
		Items.SHELTER_POTTERY_SHERD, Items.ANGLER_POTTERY_SHERD, Items.SNORT_POTTERY_SHERD, Items.HEARTBREAK_POTTERY_SHERD, Items.FRIEND_POTTERY_SHERD,
		Items.SHEAF_POTTERY_SHERD, Items.HEART_POTTERY_SHERD, Items.DANGER_POTTERY_SHERD, Items.BURN_POTTERY_SHERD, Items.HOWL_POTTERY_SHERD);

	/** An item for emeralds. An enchantment, if any, is on a book at level 3. */
	private record Trade(Item gives, int count, @org.jetbrains.annotations.Nullable ResourceKey<Enchantment> book, int emeralds, int maxUses, int xp) {
		private Trade(Item gives, int count, int emeralds, int maxUses, int xp) {
			this(gives, count, null, emeralds, maxUses, xp);
		}

		private MerchantOffer offer(ServerLevel level) {
			ItemStack result = this.book == null ? new ItemStack(this.gives, this.count) : EnchantedBookItem.createForEnchantment(
				new EnchantmentInstance(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(this.book), 3));
			return new MerchantOffer(new ItemCost(Items.EMERALD, this.emeralds), result, this.maxUses, this.xp, 0.05F);
		}
	}

	/** The trades of a merchant, of which it takes {@code amount} at random. */
	private record TradeSet(int amount, List<Trade> trades) {}

	/** By profession and level, or by the pool of the wandering trader. The nautilus armor of the uncommon ones is newer than 1.21.1. */
	private static final Map<String, TradeSet> SETS = Map.ofEntries(
		Map.entry("armorer/level_2", trims(12, 10, Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE, Items.TIDE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.DUNE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WILD_ARMOR_TRIM_SMITHING_TEMPLATE)),
		Map.entry("armorer/level_3", trims(16, 15, Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE, Items.VEX_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SILENCE_ARMOR_TRIM_SMITHING_TEMPLATE, Items.WARD_ARMOR_TRIM_SMITHING_TEMPLATE)),
		Map.entry("armorer/level_4", trims(20, 20, Items.WAYFINDER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.SHAPER_ARMOR_TRIM_SMITHING_TEMPLATE, Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE)),
		Map.entry("armorer/level_5", trims(24, 25, Items.FLOW_ARMOR_TRIM_SMITHING_TEMPLATE, Items.BOLT_ARMOR_TRIM_SMITHING_TEMPLATE)),
		Map.entry("cartographer/level_3", new TradeSet(1, List.of(new Trade(Items.FLOW_BANNER_PATTERN, 1, 16, 4, 10)))),
		Map.entry("cartographer/level_4", new TradeSet(1, List.of(new Trade(Items.GUSTER_BANNER_PATTERN, 1, 16, 4, 15)))),
		Map.entry("fisherman/level_2", new TradeSet(2, List.of(new Trade(Items.PRISMARINE_SHARD, 2, 1, 16, 2), new Trade(Items.PRISMARINE_CRYSTALS, 2, 3, 12, 2)))),
		Map.entry("fisherman/level_3", new TradeSet(1, List.of(new Trade(Items.SPONGE, 1, 12, 4, 5)))),
		Map.entry("fisherman/level_5", new TradeSet(1, List.of(new Trade(Items.HEART_OF_THE_SEA, 1, 64, 1, 30)))),
		Map.entry("librarian/level_3", new TradeSet(1, List.of(new Trade(Items.ENCHANTED_BOOK, 1, Enchantments.SWIFT_SNEAK, 30, 2, 10)))),
		Map.entry("librarian/level_4", new TradeSet(1, List.of(new Trade(Items.ENCHANTED_BOOK, 1, Enchantments.WIND_BURST, 30, 2, 15)))),
		Map.entry("weaponsmith/level_5", new TradeSet(1, List.of(new Trade(Items.WIND_CHARGE, 4, 3, 6, 15)))),
		Map.entry("wandering_trader/common", new TradeSet(1, SHERDS.stream().map(sherd -> new Trade(sherd, 1, 2, 1, 0)).toList())),
		Map.entry("wandering_trader/uncommon", new TradeSet(1, List.of(new Trade(Items.SNIFFER_EGG, 1, 5, 1, 0)))),
		Map.entry("wandering_trader/echo_shard", new TradeSet(1, List.of(new Trade(Items.ECHO_SHARD, 1, 6, 1, 0))))
	);

	private static TradeSet trims(int emeralds, int xp, Item... templates) {
		return new TradeSet(1, java.util.Arrays.stream(templates).map(template -> new Trade(template, 1, emeralds, 1, xp)).toList());
	}

	/** True in a cube world that has the setting on. Other worlds keep vanilla loot. */
	public static boolean enabled(ServerLevel level) {
		return CubeSettings.of(level.getServer().overworld().getChunkSource().getGenerator()).extraItemSources();
	}

	/** Adds the trade set at {@code path} to the offers of a merchant, if the setting is on and the set exists. */
	public static void addTradeSet(AbstractVillager merchant, String path) {
		TradeSet set = SETS.get(path);
		if (set == null || !(merchant.level() instanceof ServerLevel level) || !enabled(level)) {
			return;
		}
		List<Trade> left = new ArrayList<>(set.trades());
		for (int i = 0; i < set.amount() && !left.isEmpty(); i++) {
			merchant.getOffers().add(left.remove(merchant.getRandom().nextInt(left.size())).offer(level));
		}
	}

	/** Loot tables use this as the condition {@code cubism:extra_item_sources}. */
	public record Condition() implements LootItemCondition {
		public static final LootItemConditionType TYPE = new LootItemConditionType(MapCodec.unit(new Condition()));

		@Override
		public LootItemConditionType getType() {
			return TYPE;
		}

		@Override
		public boolean test(LootContext context) {
			return enabled(context.getLevel());
		}
	}

	public static void register() {
		Registry.register(BuiltInRegistries.LOOT_CONDITION_TYPE, ResourceLocation.fromNamespaceAndPath(CubismMod.MOD_ID, "extra_item_sources"), Condition.TYPE);
	}

	private ExtraItemSources() {
	}
}

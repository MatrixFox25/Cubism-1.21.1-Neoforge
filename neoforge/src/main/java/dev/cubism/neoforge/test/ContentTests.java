package dev.cubism.neoforge.test;

import dev.cubism.cube.SeamLayout;
import dev.cubism.gravity.GravityLock;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerData;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Portals between the two cubes, and the items of the mod. */
@GameTestHolder("cubism")
@PrefixGameTestTemplate(false)
public final class ContentTests {
	/** A portal on each face of the overworld leads to the same face of the Nether, not to a scaled storage position. */
	@GameTest(template = "empty", timeoutTicks = 100000)
	public static void portalKeepsFace(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ServerLevel nether = level.getServer().getLevel(Level.NETHER);
		SeamLayout from = SeamLayout.of(level);
		SeamLayout to = SeamLayout.of(nether);
		helper.assertTrue(from != null && to != null, "both levels are cubes");
		var entity = EntityType.PIG.create(level);
		for (int face = 0; face < SeamLayout.FACES.length; face++) {
			entity.setPos(from.offsetX(face) + 40.5, 100, 24.5);
			var portal = (NetherPortalBlock) Blocks.NETHER_PORTAL;
			var transition = portal.getPortalDestination(level, entity, entity.blockPosition());
			helper.assertTrue(transition != null, "a portal on face " + face + " leads somewhere");
			BlockPos exit = BlockPos.containing(transition.pos());
			helper.assertTrue(to.faceIndexAt(exit.getX()) == face && to.insideWedge(exit.getX(), exit.getY(), exit.getZ()),
				"the portal on face " + SeamLayout.FACES[face] + " led to " + exit);
		}
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void steadfastBrews(GameTestHelper helper) {
		var brewing = helper.getLevel().potionBrewing();
		ItemStack result = brewing.mix(new ItemStack(Items.SHULKER_SHELL), PotionContents.createItemStack(Items.POTION, Potions.AWKWARD));
		helper.assertTrue(result.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
			.is(GravityLock.STEADFAST_POTION), "awkward potion and shulker shell gave " + result);
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void bootsHoldGravity(GameTestHelper helper) {
		var recipes = helper.getLevel().getRecipeManager();
		for (String name : new String[] {"heavy_boots", "heavy_upgrade_smithing_template"}) {
			var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("cubism", name);
			helper.assertTrue(recipes.byKey(id).isPresent(), "the recipe " + name + " loaded");
		}
		var player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemSlot(EquipmentSlot.FEET, new ItemStack(GravityLock.HEAVY_BOOTS));
		GravityLock.tickBoots(player);
		helper.assertTrue(player.hasEffect(GravityLock.STEADFAST), "worn boots give Steadfast");
		player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
		GravityLock.tickBoots(player);
		helper.assertTrue(!player.hasEffect(GravityLock.STEADFAST), "taking them off removes it");
		helper.succeed();
	}

	@GameTest(template = "empty")
	public static void armorerSellsTemplate(GameTestHelper helper) {
		Villager villager = EntityType.VILLAGER.create(helper.getLevel());
		villager.setVillagerData(new VillagerData(villager.getVillagerData().getType(), VillagerProfession.ARMORER, 1));
		villager.getOffers();
		villager.setVillagerData(villager.getVillagerData().setLevel(2));
		var method = net.neoforged.fml.util.ObfuscationReflectionHelper.findMethod(Villager.class, "updateTrades");
		try {
			method.invoke(villager);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException(e);
		}
		helper.assertTrue(villager.getOffers().stream().anyMatch(offer -> offer.getResult().is(GravityLock.HEAVY_UPGRADE_TEMPLATE)),
			"a level 2 armorer offers the template");
		helper.succeed();
	}
}

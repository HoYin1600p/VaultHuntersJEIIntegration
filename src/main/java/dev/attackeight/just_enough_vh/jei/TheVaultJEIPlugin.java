package dev.attackeight.just_enough_vh.jei;

import dev.attackeight.just_enough_vh.JustEnoughVH;
import dev.attackeight.just_enough_vh.JustEnoughVH.ModConfig;
import dev.attackeight.just_enough_vh.jei.category.*;
import dev.attackeight.just_enough_vh.jei.compat.JERCompatibility;
import iskallia.vault.VaultMod;
import iskallia.vault.init.ModBlocks;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModItems;
import iskallia.vault.integration.jei.lootinfo.LootInfo;
import iskallia.vault.integration.jei.lootinfo.LootInfoGroupDefinitionRegistry;
import iskallia.vault.integration.jei.lootinfo.LootInfoRecipeCategory;
import iskallia.vault.item.data.InscriptionData;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.List;
import java.util.function.Supplier;

import static dev.attackeight.just_enough_vh.jei.JEIRecipeProvider.*;
import static mezz.jei.api.recipe.RecipeIngredientRole.INPUT;
import static mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT;

@JeiPlugin
@SuppressWarnings("unused")
@ParametersAreNonnullByDefault
public class TheVaultJEIPlugin implements IModPlugin {

    public static final RecipeType<ForgeItem> CATALYSTS = RecipeType.create(JustEnoughVH.ID, "forge_catalysts", ForgeItem.class);
    public static final RecipeType<ForgeItem> TOOLS = RecipeType.create(JustEnoughVH.ID, "forge_tools", ForgeItem.class);
    public static final RecipeType<ForgeItem> GEAR = RecipeType.create(JustEnoughVH.ID, "forge_gear", ForgeItem.class);
    public static final RecipeType<ForgeItem> TRINKETS = RecipeType.create(JustEnoughVH.ID, "trinket", ForgeItem.class);
    public static final RecipeType<ForgeItem> INSCRIPTIONS = RecipeType.create(JustEnoughVH.ID, "forge_inscription", ForgeItem.class);
    public static final RecipeType<ForgeItem> JEWEL_CRAFTING = RecipeType.create(JustEnoughVH.ID, "jewel_crafting", ForgeItem.class);
    public static final RecipeType<ForgeItem> DECK_CRAFTING = RecipeType.create(JustEnoughVH.ID, "deck_crafting", ForgeItem.class);
    public static final RecipeType<ForgeItem> AUGMENT_STATION = RecipeType.create(JustEnoughVH.ID, "augment_station", ForgeItem.class);
    public static final RecipeType<ForgeItem> COMPANION_RELIC = RecipeType.create(JustEnoughVH.ID, "companion_relic_crafting", ForgeItem.class);
    public static final RecipeType<ForgeItem> COMPANION_TRAIL = RecipeType.create(JustEnoughVH.ID, "companion_trail_crafting", ForgeItem.class);

    public static final RecipeType<RecyclerRecipe> VAULT_RECYCLER = RecipeType.create(JustEnoughVH.ID, "vault_recycler", RecyclerRecipe.class);

    public static final RecipeType<EggLootInfo> EGG_DROPS = RecipeType.create(JustEnoughVH.ID, "egg_drops", EggLootInfo.class);

    public static final RecipeType<LabeledLootInfo> BLACK_MARKET = RecipeType.create(JustEnoughVH.ID, "black_market", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> MOD_BOX = RecipeType.create(JustEnoughVH.ID, "mod_box", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> BOUNTY_REWARDS = RecipeType.create(JustEnoughVH.ID, "bounty_rewards", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> SHOP_PEDESTAL = RecipeType.create(JustEnoughVH.ID, "shop_pedestal", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> ALTAR_INGREDIENTS = RecipeType.create(JustEnoughVH.ID, "altar_ingredients", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> CHALLENGE_ACTION_LOOT = RecipeType.create(JustEnoughVH.ID, "challenge_action_loot", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> CHAMPION_LOOT = RecipeType.create(JustEnoughVH.ID, "champion_loot", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> DRAGON_GOBLINS = RecipeType.create(JustEnoughVH.ID, "dragon_goblins", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> ROYALE_LOOT = RecipeType.create(JustEnoughVH.ID, "royale_loot", LabeledLootInfo.class);

    // Optional
    public static final RecipeType<LootInfo> MYSTERY_BOX = RecipeType.create(JustEnoughVH.ID, "mystery_box", LootInfo.class);
    public static final RecipeType<LabeledLootInfo> MATERIAL_BOX = RecipeType.create(JustEnoughVH.ID, "material_box", LabeledLootInfo.class);

    // Vault Additions
    public static final RecipeType<LabeledLootInfo> VA_ARENA_STATUE = RecipeType.create(JustEnoughVH.ID, "va_arena_statue", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> VA_GIFT_STATUE = RecipeType.create(JustEnoughVH.ID, "va_gift_statue", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> VA_MEGA_GIFT_STATUE = RecipeType.create(JustEnoughVH.ID, "va_mega_gift_statue", LabeledLootInfo.class);
    public static final RecipeType<LabeledLootInfo> VA_VAULT_STATUE = RecipeType.create(JustEnoughVH.ID, "va_vault_statue", LabeledLootInfo.class);

    @Nullable
    private static volatile IJeiRuntime jeiRuntime;

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jeiRuntime = runtime;
    }

    @Nullable
    public static IJeiRuntime getJeiRuntime() {
        return jeiRuntime;
    }

    @Nullable
    private static Item getMysteryBoxItem() {
        Item item = ForgeRegistries.ITEMS.getValue(VaultMod.id("mystery_box"));
        return (item != null && item != Items.AIR) ? item : null;
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CATALYST_INFUSION_TABLE), CATALYSTS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.TOOL_STATION), TOOLS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.VAULT_FORGE), GEAR);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.TRINKET_FORGE), TRINKETS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.INSCRIPTION_TABLE), INSCRIPTIONS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.JEWEL_CRAFTING_TABLE), JEWEL_CRAFTING);
        if (DeckCraftingCompat.isAvailable()) {
            registration.addRecipeCatalyst(new ItemStack(ModBlocks.DECK_CRAFTING_STATION), DECK_CRAFTING);
        }
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.AUGMENT_STATION), AUGMENT_STATION);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.RELIC_CRAFTING_TABLE), COMPANION_RELIC);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.RELIC_CRAFTING_TABLE), COMPANION_TRAIL);
        registration.addRecipeCatalyst(new ItemStack(ModItems.MYSTERY_EGG), EGG_DROPS);
        registration.addRecipeCatalyst(new ItemStack(ModItems.MYSTERY_HOSTILE_EGG), EGG_DROPS);
        registration.addRecipeCatalyst(new ItemStack(ModItems.VAULT_HOSTILE_EGG), EGG_DROPS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BLACK_MARKET), BLACK_MARKET);
        registration.addRecipeCatalyst(new ItemStack(ModItems.MOD_BOX), MOD_BOX);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BOUNTY_BLOCK), BOUNTY_REWARDS);
        // Shop Pedestal intentionally omits a catalyst because modpack scripts hide the pedestal item in JEI,
        // which would otherwise cause JEI to hide the entire category.
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.VAULT_ALTAR), ALTAR_INGREDIENTS);
        registration.addRecipeCatalyst(new ItemStack(ModItems.VAULT_ROCK), ALTAR_INGREDIENTS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.VAULT_RECYCLER), VAULT_RECYCLER);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.RAID_CONTROLLER), CHALLENGE_ACTION_LOOT);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ELITE_CONTROLLER), CHALLENGE_ACTION_LOOT);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.X_MARK_CONTROLLER), CHALLENGE_ACTION_LOOT);
        registration.addRecipeCatalyst(new ItemStack(ModItems.INSCRIPTION), DRAGON_GOBLINS);
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.ROYALE_CRATE), ROYALE_LOOT);

        LootInfoGroupDefinitionRegistry.get().forEach((location, groupDefinition) ->
                registration.addRecipeCatalyst(groupDefinition.itemStack(), adapt(groupDefinition.recipeType())));

        if (ModConfig.shouldShow()) {
            // Mystery Box intentionally omits a catalyst because modpack scripts hide the item in JEI,
            // which would otherwise cause JEI to hide the entire category even when enable_hidden = true.
            registration.addRecipeCatalyst(new ItemStack(ModItems.MATERIAL_BOX), MATERIAL_BOX);
        }

        if (JustEnoughVH.vaLoaded()) {
            try {
                VaultAdditionsJEIPlugin.registerStatueCatalysts(registration);
            } catch (RuntimeException | LinkageError e) {
                JustEnoughVH.LOGGER.warn("Failed to register Vault Additions JEI catalysts", e);
            }
        }

        JERCompatibility.registerEggMobDropCatalysts(registration);
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, CATALYSTS, ModBlocks.CATALYST_INFUSION_TABLE));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, TOOLS, ModBlocks.TOOL_STATION));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, GEAR, ModBlocks.VAULT_FORGE));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, TRINKETS, ModBlocks.TRINKET_FORGE));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, INSCRIPTIONS, ModBlocks.INSCRIPTION_TABLE));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, JEWEL_CRAFTING, ModBlocks.JEWEL_CRAFTING_TABLE));
        if (DeckCraftingCompat.isAvailable()) {
            registration.addRecipeCategories(makeForgeItemCategory(guiHelper, DECK_CRAFTING, ModBlocks.DECK_CRAFTING_STATION));
        }
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, AUGMENT_STATION, ModBlocks.AUGMENT_STATION));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, COMPANION_RELIC, ModBlocks.RELIC_CRAFTING_TABLE));
        registration.addRecipeCategories(makeForgeItemCategory(guiHelper, COMPANION_TRAIL, ModBlocks.RELIC_CRAFTING_TABLE));
        registration.addRecipeCategories(new EggLootInfoRecipeCategory(guiHelper, EGG_DROPS, new ItemStack(ModItems.MYSTERY_EGG), new TextComponent("Egg Loot Pools")));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, BLACK_MARKET, ModBlocks.BLACK_MARKET));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, MOD_BOX, ModItems.MOD_BOX));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, BOUNTY_REWARDS, ModBlocks.BOUNTY_BLOCK));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, SHOP_PEDESTAL, ModBlocks.SHOP_PEDESTAL));
        registration.addRecipeCategories(makeLabeledIngredientPoolCategory(guiHelper, ALTAR_INGREDIENTS, ModBlocks.VAULT_ALTAR));
        registration.addRecipeCategories(makeRecyclerCategory(guiHelper, VAULT_RECYCLER, ModBlocks.VAULT_RECYCLER));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, CHALLENGE_ACTION_LOOT, ModBlocks.RAID_CONTROLLER));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, CHAMPION_LOOT, ModItems.SCAVENGER_TREASURE_GOBLET, new TextComponent("Champion Loot")));
        registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, ROYALE_LOOT, ModBlocks.ROYALE_CRATE, new TextComponent("Royale Loot")));

        LootInfoGroupDefinitionRegistry.get().forEach((location, groupDefinition) ->
                registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper,
                        adapt(groupDefinition.recipeType()), groupDefinition.itemStack().getItem(), groupDefinition.titleComponent())));

        if (ModConfig.shouldShow()) {
            Item mysteryBox = getMysteryBoxItem();
            if (mysteryBox != null) {
                registration.addRecipeCategories(makeLootInfoCategory(guiHelper, MYSTERY_BOX, mysteryBox));
            }
            registration.addRecipeCategories(makeLabeledLootInfoCategory(guiHelper, MATERIAL_BOX, ModItems.MATERIAL_BOX));
        }
        if (JustEnoughVH.vaLoaded()) {
            try {
                VaultAdditionsJEIPlugin.registerStatueCategories(registration, guiHelper);
            } catch (RuntimeException | LinkageError e) {
                JustEnoughVH.LOGGER.warn("Failed to register Vault Additions JEI categories", e);
            }
        }

        ItemStack dragonInscription = new ItemStack(ModItems.INSCRIPTION);
        InscriptionData dragonData = InscriptionData.from(dragonInscription);
        dragonData.setModel(7);
        dragonData.write(dragonInscription);
        registration.addRecipeCategories(new LabeledLootInfoRecipeCategory(guiHelper, DRAGON_GOBLINS, dragonInscription, new TextComponent("Goblin Drops"), OUTPUT));

        JERCompatibility.registerEggMobDropCategories(registration);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        JustEnoughVH.BLACK_MARKET_ITEMS.clear();
        JustEnoughVH.OMEGA_BLACK_MARKET_ITEMS.clear();
        JustEnoughVH.SHOP_PEDESTAL_ITEMS.clear();

        safeRegister(registration, CATALYSTS, () -> getForgeRecipes(ModConfigs.CATALYST_RECIPES));
        safeRegister(registration, TOOLS, () -> getForgeRecipes(ModConfigs.TOOL_RECIPES));
        safeRegister(registration, GEAR, () -> getForgeRecipes(ModConfigs.GEAR_RECIPES));
        safeRegister(registration, TRINKETS, () -> getForgeRecipes(ModConfigs.TRINKET_RECIPES));
        safeRegister(registration, INSCRIPTIONS, () -> getForgeRecipes(ModConfigs.INSCRIPTION_RECIPES));
        safeRegister(registration, JEWEL_CRAFTING, () -> getForgeRecipes(ModConfigs.JEWEL_CRAFTING_RECIPES));
        if (DeckCraftingCompat.isAvailable()) {
            safeRegister(registration, DECK_CRAFTING, JEIRecipeProvider::getDeckRecipes);
        }
        safeRegister(registration, COMPANION_RELIC, () -> getForgeRecipes(ModConfigs.COMPANION_RELIC_CRAFTING));
        safeRegister(registration, COMPANION_TRAIL, () -> getForgeRecipes(ModConfigs.COMPANION_TRAIL_CRAFTING));
        safeRegister(registration, EGG_DROPS, JEIRecipeProvider::getEggLootRecipes);
        safeRegister(registration, BLACK_MARKET, JEIRecipeProvider::getBlackMarketLoot);
        safeRegister(registration, MOD_BOX, JEIRecipeProvider::getModBoxLoot);
        safeRegister(registration, BOUNTY_REWARDS, JEIRecipeProvider::getBountyRewards);
        safeRegister(registration, SHOP_PEDESTAL, JEIRecipeProvider::getShopPedestalLoot);
        safeRegister(registration, ALTAR_INGREDIENTS, JEIRecipeProvider::getAltarIngredients);
        safeRegister(registration, VAULT_RECYCLER, JEIRecipeProvider::getRecyclerRecipes);
        safeRegister(registration, CHALLENGE_ACTION_LOOT, JEIRecipeProvider::getChallengeActionLoot);
        safeRegister(registration, CHAMPION_LOOT, JEIRecipeProvider::getChampionLoot);
        safeRegister(registration, AUGMENT_STATION, JEIRecipeProvider::getAugmentRecipes);
        safeRegister(registration, DRAGON_GOBLINS, JEIRecipeProvider::getDragonGoblinDrops);
        safeRegister(registration, ROYALE_LOOT, JEIRecipeProvider::getRoyaleLoot);

        LootInfoGroupDefinitionRegistry.get().forEach((location, groupDefinition) ->
                safeRegister(registration, adapt(groupDefinition.recipeType()), () -> labelDefaultLootInfo(location)));

        if (ModConfig.shouldShow()) {
            if (getMysteryBoxItem() != null && ModConfigs.MYSTERY_BOX != null && ModConfigs.MYSTERY_BOX.POOL != null) {
                safeRegister(registration, MYSTERY_BOX, () -> getFromPool(ModConfigs.MYSTERY_BOX.POOL));
            }
            safeRegister(registration, MATERIAL_BOX, JEIRecipeProvider::getMaterialBoxLoot);
        }
        if (JustEnoughVH.vaLoaded()) {
            try {
                VaultAdditionsJEIPlugin.registerStatueRecipes(registration);
            } catch (RuntimeException | LinkageError e) {
                JustEnoughVH.LOGGER.warn("Failed to register Vault Additions JEI recipes", e);
            }
        }

        JERCompatibility.registerEggMobDrops(registration);
    }

    static <T> void safeRegister(IRecipeRegistration registration, RecipeType<T> type, Supplier<List<T>> supplier) {
        try {
            List<T> recipes = supplier.get();
            if (recipes != null && !recipes.isEmpty()) {
                registration.addRecipes(type, recipes);
            } else {
                JustEnoughVH.LOGGER.debug("JEI recipe provider for {} returned 0 recipes", type.getUid());
            }
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.warn("Failed to register JEI recipes for {}", type.getUid(), e);
        }
    }

    @Override
    public @NotNull ResourceLocation getPluginUid() {
        return JustEnoughVH.rl("jei_integration");
    }

    public static LootInfoRecipeCategory makeLootInfoCategory(IGuiHelper guiHelper, RecipeType<LootInfo> recipeType, ItemLike icon) {
        return new LootInfoRecipeCategory(guiHelper, recipeType, new ItemStack(icon), icon.asItem().getName(new ItemStack(icon)));
    }

    public static LabeledLootInfoRecipeCategory makeLabeledLootInfoCategory(IGuiHelper guiHelper, RecipeType<LabeledLootInfo> recipeType, ItemLike icon) {
        return new LabeledLootInfoRecipeCategory(guiHelper, recipeType, new ItemStack(icon), OUTPUT);
    }

    public static LabeledLootInfoRecipeCategory makeLabeledLootInfoCategory(IGuiHelper guiHelper, RecipeType<LabeledLootInfo> recipeType, ItemLike icon, Component title) {
        return new LabeledLootInfoRecipeCategory(guiHelper, recipeType, new ItemStack(icon), title, OUTPUT);
    }

    public static LabeledLootInfoRecipeCategory makeLabeledIngredientPoolCategory(IGuiHelper guiHelper, RecipeType<LabeledLootInfo> recipeType, ItemLike icon) {
        return new LabeledLootInfoRecipeCategory(guiHelper, recipeType, new ItemStack(icon), INPUT);
    }

    public static VaultRecyclerRecipeCategory makeRecyclerCategory(IGuiHelper guiHelper, RecipeType<RecyclerRecipe> recipeType, ItemLike icon) {
        return new VaultRecyclerRecipeCategory(guiHelper, recipeType);
    }

    public static ForgeItemRecipeCategory makeForgeItemCategory(IGuiHelper guiHelper, RecipeType<ForgeItem> recipeType, ItemLike icon) {
        return new ForgeItemRecipeCategory(guiHelper, recipeType, new ItemStack(icon));
    }
}

package dev.attackeight.just_enough_vh.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.attackeight.just_enough_vh.JustEnoughVH;
import iskallia.vault.VaultMod;
import iskallia.vault.block.PlaceholderBlock;
import iskallia.vault.config.AugmentStationConfig;
import iskallia.vault.config.LegacyLootTablesConfig;
import iskallia.vault.config.LootInfoConfig;
import iskallia.vault.config.OmegaSoulShardConfig;
import iskallia.vault.config.ShopPedestalConfig;
import iskallia.vault.config.SoulShardConfig;
import iskallia.vault.config.VaultRecyclerConfig;
import iskallia.vault.config.altar.entry.AltarIngredientEntry;
import iskallia.vault.config.entry.ChanceItemStackEntry;
import iskallia.vault.config.entry.ConditionalChanceItemStackEntry;
import iskallia.vault.config.entry.IntRangeEntry;
import iskallia.vault.config.entry.LevelEntryList;
import iskallia.vault.config.entry.recipe.ConfigDeckRecipe;
import iskallia.vault.config.entry.recipe.ConfigForgeRecipe;
import iskallia.vault.config.entry.vending.ProductEntry;
import iskallia.vault.config.recipe.ForgeRecipesConfig;
import iskallia.vault.core.Version;
import iskallia.vault.core.data.key.LootPoolKey;
import iskallia.vault.core.data.key.LootTableKey;
import iskallia.vault.core.data.key.PaletteKey;
import iskallia.vault.core.vault.VaultRegistry;
import iskallia.vault.core.vault.challenge.action.ChallengeAction;
import iskallia.vault.core.vault.challenge.action.FloatingItemRewardChallengeAction;
import iskallia.vault.core.vault.challenge.action.PoolChallengeAction;
import iskallia.vault.core.vault.challenge.action.PoolChallengeAction.Config.LevelPool;
import iskallia.vault.core.vault.challenge.action.ReferenceChallengeAction;
import iskallia.vault.core.vault.challenge.action.TileRewardChallengeAction;
import iskallia.vault.core.vault.challenge.action.VanillaAttributeChallengeAction;
import iskallia.vault.core.world.data.entity.PartialCompoundNbt;
import iskallia.vault.core.world.data.tile.PartialTile;
import iskallia.vault.core.world.loot.LootPool;
import iskallia.vault.core.world.loot.LootTable;
import iskallia.vault.core.world.loot.entry.CrystalLootEntry;
import iskallia.vault.core.world.loot.entry.ItemLootEntry;
import iskallia.vault.core.world.loot.entry.ReferenceLootEntry;
import iskallia.vault.core.world.processor.Palette;
import iskallia.vault.core.world.processor.tile.LeveledTileProcessor;
import iskallia.vault.core.world.processor.tile.TileProcessor;
import iskallia.vault.core.world.processor.tile.WeightedTileProcessor;
import iskallia.vault.gear.VaultGearRarity;
import iskallia.vault.gear.crafting.recipe.VaultForgeRecipe;
import iskallia.vault.gear.data.AttributeGearData;
import iskallia.vault.init.ModBlocks;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModGearAttributes;
import iskallia.vault.init.ModItems;
import iskallia.vault.integration.jei.lootinfo.LootInfo;
import iskallia.vault.item.AugmentItem;
import iskallia.vault.item.gear.RecyclableItem;
import iskallia.vault.tags.ModItemTags;
import iskallia.vault.task.ProgressConfiguredTask;
import iskallia.vault.task.Task;
import iskallia.vault.util.data.WeightedList;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITag;
import net.minecraftforge.registries.tags.ITagManager;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicInteger;

public class JEIRecipeProvider {

    private record RecyclerDisplayEntry(ItemStack stack, float chance, int minCount, int maxCount) {
    }

    public static <R extends VaultForgeRecipe, T extends ConfigForgeRecipe<R>, S extends ForgeRecipesConfig<T, R>> List<ForgeItem> getForgeRecipes(@Nullable S config) {
        if (config == null || config.getConfigRecipes() == null) {
            return List.of();
        }
        List<ForgeItem> recipes = new ArrayList<>();
        config.getConfigRecipes().forEach(b -> {
            if (b == null) {
                return;
            }
            R recipe = b.makeRecipe();
            if (recipe != null) {
                recipes.add(new ForgeItem(recipe.getInputs(), recipe.getDisplayOutput(100)));
            }
        });
        return recipes;
    }

    public static List<ForgeItem> getDeckRecipes() {
        if (ModConfigs.DECK_CRAFTING_RECIPES == null || ModConfigs.DECK_CRAFTING_RECIPES.getConfigRecipes() == null) {
            return List.of();
        }
        List<ForgeItem> recipes = new ArrayList<>();
        for (ConfigDeckRecipe entry : ModConfigs.DECK_CRAFTING_RECIPES.getConfigRecipes()) {
            if (entry == null) {
                continue;
            }
            VaultForgeRecipe forgeRecipe = entry.makeRecipe();
            if (forgeRecipe == null) {
                continue;
            }
            ItemStack output = forgeRecipe.getDisplayOutput(100);
            if (output == null || output.isEmpty()) {
                continue;
            }
            output = output.copy();
            Task task = entry.getDiscoveryTask();
            if (task != null) {
                appendDiscoveryTaskLore(output, task);
            }
            recipes.add(new ForgeItem(forgeRecipe.getInputs(), output));
        }
        return recipes;
    }

    private static void appendDiscoveryTaskLore(ItemStack output, Task task) {
        if (task.getRenderer() == null) {
            return;
        }
        Optional<JsonObject> rendererJsonOpt = task.getRenderer().writeJson();
        if (rendererJsonOpt.isEmpty()) {
            return;
        }
        JsonElement titleElem = rendererJsonOpt.get().get("title");
        if (titleElem == null || !titleElem.isJsonObject()) {
            return;
        }
        JsonElement textElem = titleElem.getAsJsonObject().get("text");
        if (textElem == null || !textElem.isJsonPrimitive()) {
            return;
        }

        MutableComponent taskLabel = new TextComponent("Unlock Task: ");
        taskLabel.append(textElem.getAsString());

        if (task instanceof ProgressConfiguredTask<?, ?> pgt && pgt.getCounter() != null) {
            Optional<JsonObject> counterJsonOpt = pgt.getCounter().writeJson();
            if (counterJsonOpt.isPresent()) {
                JsonElement targetElem = counterJsonOpt.get().get("target");
                if (targetElem != null && targetElem.isJsonObject()) {
                    JsonElement countElem = targetElem.getAsJsonObject().get("count");
                    if (countElem != null && countElem.isJsonPrimitive()) {
                        taskLabel.append(" (" + countElem.getAsInt() + ")");
                    }
                }
            }
        }

        CompoundTag nbt = output.getOrCreateTagElement("display");
        ListTag list = nbt.getList("Lore", 8);
        list.add(StringTag.valueOf(Component.Serializer.toJson(taskLabel.withStyle(ChatFormatting.YELLOW))));
        nbt.put("Lore", list);
    }

    public static List<EggLootInfo> getEggLootRecipes() {
        List<EggLootInfo> recipes = new ArrayList<>();
        recipes.addAll(EggLootInfo.pages(
                new ItemStack(ModItems.MYSTERY_EGG),
                ModConfigs.MYSTERY_EGG != null ? getEggPoolLoot(ModConfigs.MYSTERY_EGG.POOL) : List.of(),
                "Mystery Egg",
                "Source: mystery_egg.json"));
        recipes.addAll(EggLootInfo.pages(
                new ItemStack(ModItems.MYSTERY_HOSTILE_EGG),
                ModConfigs.MYSTERY_HOSTILE_EGG != null ? getEggPoolLoot(ModConfigs.MYSTERY_HOSTILE_EGG.POOL) : List.of(),
                "Mystery Hostile Egg",
                "Source: mystery_hostile_egg.json"));
        recipes.addAll(EggLootInfo.pages(
                new ItemStack(ModItems.VAULT_HOSTILE_EGG),
                ModConfigs.VAULT_HOSTILE_EGG != null ? getEggPoolLoot(ModConfigs.VAULT_HOSTILE_EGG.POOL) : List.of(),
                "Vault Hostile Egg",
                "Source: vault_hostile_egg.json"));
        return recipes;
    }

    public static List<ItemStack> getEggPoolLoot(@Nullable WeightedList<ProductEntry> pool) {
        if (pool == null || pool.isEmpty()) {
            return List.of();
        }
        List<ItemStack> loot = new ArrayList<>();
        int total = pool.getTotalWeight();
        pool.forEach(entry -> {
            try {
                ItemStack stack = addWeight(entry, total);
                if (!stack.isEmpty()) {
                    loot.add(stack);
                }
            } catch (RuntimeException e) {
                JustEnoughVH.LOGGER.debug("Skipping malformed egg pool entry", e);
            }
        });
        return loot;
    }

    public static List<LootInfo> getFromPool(@Nullable WeightedList<ProductEntry> pool) {
        if (pool == null || pool.isEmpty()) {
            return List.of();
        }
        List<ItemStack> loot = new ArrayList<>();
        int total = pool.getTotalWeight();
        pool.forEach(b -> {
            try {
                ItemStack stack = addWeight(b, total);
                if (!stack.isEmpty()) {
                    loot.add(stack);
                }
            } catch (RuntimeException e) {
                JustEnoughVH.LOGGER.debug("Skipping malformed pool entry", e);
            }
        });
        return loot.isEmpty() ? List.of() : List.of(new LootInfo(loot));
    }

    public static ItemStack addWeight(WeightedList.Entry<ProductEntry> productEntry, int totalWeight) {
        if (productEntry == null || productEntry.value == null) {
            return ItemStack.EMPTY;
        }
        boolean usesTag = productEntry.value.tag != null && !productEntry.value.tag.isEmpty();
        if (!usesTag) {
            if (productEntry.value.id == null || productEntry.value.id.isEmpty()) {
                return ItemStack.EMPTY;
            }
            Item item = productEntry.value.getItem();
            if (item == null) {
                return ItemStack.EMPTY;
            }
            ResourceLocation itemKey = item.getRegistryName();
            if (itemKey == null || !ForgeRegistries.ITEMS.containsKey(itemKey)) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack generated = productEntry.value.generateItemStack();
        if (generated == null || generated.isEmpty()) {
            return ItemStack.EMPTY;
        }
        return formatItemStack(generated, productEntry.value.amountMin,
                productEntry.value.amountMax, productEntry.weight, totalWeight);
    }

    public static List<LabeledLootInfo> labelDefaultLootInfo(ResourceLocation location) {
        if (ModConfigs.LOOT_INFO_CONFIG == null || ModConfigs.LOOT_INFO_CONFIG.getLootInfoMap() == null) {
            return List.of();
        }
        List<LabeledLootInfo> toReturn = new ArrayList<>();
        Set<ResourceLocation> lootTableKeys = getLootTableKeysForLootInfoGroup(location);
        LootInfoConfig.LootInfo infoConfigLootInfo = ModConfigs.LOOT_INFO_CONFIG.getLootInfoMap().get(location);
        if (infoConfigLootInfo == null || infoConfigLootInfo.lootTableKeys == null) {
            return List.of();
        }
        for (ResourceLocation lootTableId : lootTableKeys) {
            LootTableKey tableKey = VaultRegistry.LOOT_TABLE.getKey(lootTableId);
            if (tableKey == null) {
                continue;
            }
            LootTable lootTable = tableKey.get(Version.latest());
            if (lootTable == null) {
                continue;
            }
            var tableData = infoConfigLootInfo.lootTableKeys.get(lootTableId);
            if (tableData == null) {
                continue;
            }
            List<ItemStack> itemStacks = processLegacyLootTable(lootTable);
            Component label = new TextComponent("Level: " + tableData.getLevel() + "+");
            toReturn.addAll(LabeledLootInfo.pages(itemStacks, label, null));
        }

        return toReturn;
    }

    public static RecipeType<LabeledLootInfo> adapt(RecipeType<LootInfo> oldType) {
        return RecipeType.create(JustEnoughVH.ID, oldType.getUid().getPath(), LabeledLootInfo.class);
    }

    public static Set<ResourceLocation> getLootTableKeysForLootInfoGroup(ResourceLocation lootInfoGroupKey) {
        if (ModConfigs.LOOT_INFO_CONFIG == null || ModConfigs.LOOT_INFO_CONFIG.getLootInfoMap() == null) {
            return Collections.emptySet();
        }
        LootInfoConfig.LootInfo lootInfo = ModConfigs.LOOT_INFO_CONFIG.getLootInfoMap().get(lootInfoGroupKey);
        return lootInfo != null ? lootInfo.getLootTableKeys() : Collections.emptySet();
    }

    protected static List<ForgeItem> getAugmentRecipes() {
        if (ModConfigs.AUGMENT_STATION == null) {
            return List.of();
        }
        List<ForgeItem> lootInfos = new ArrayList<>();
        Random random = new Random();
        for (AugmentStationConfig.ThemeEntry themeEntry : ModConfigs.AUGMENT_STATION.getCraftableThemes()) {
            Optional<AugmentStationConfig.TierRecipe> tierRecipeOpt = ModConfigs.AUGMENT_STATION.getRecipeForTier(themeEntry.tier);
            if (tierRecipeOpt.isEmpty() || tierRecipeOpt.get().ingredients == null) {
                continue;
            }
            List<ItemStack> itemStacks = new ArrayList<>();
            tierRecipeOpt.get().ingredients.forEach(ingredient -> itemStacks.add(ingredient.toItemStack().orElse(ItemStack.EMPTY)));
            ItemStack outputItem = new ItemStack(ModItems.AUGMENT);
            if (ModConfigs.THEME_AUGMENT_LORE != null && ModConfigs.THEME_AUGMENT_LORE.augments != null) {
                List<ResourceLocation> subThemes = ModConfigs.THEME_AUGMENT_LORE.augments.get(themeEntry.augment);
                if (subThemes != null && !subThemes.isEmpty()) {
                    ResourceLocation randomSubTheme = subThemes.get(random.nextInt(subThemes.size()));
                    outputItem = AugmentItem.create(randomSubTheme);
                }
            }
            lootInfos.add(new ForgeItem(itemStacks, outputItem));
        }

        return lootInfos;
    }

    public static List<LabeledLootInfo> getShopPedestalLoot() {
        JustEnoughVH.SHOP_PEDESTAL_ITEMS.clear();
        if (ModConfigs.SHOP_PEDESTAL == null || ModConfigs.SHOP_PEDESTAL.LEVELS == null) {
            return List.of();
        }
        List<LabeledLootInfo> lootInfo = new ArrayList<>();
        ModConfigs.SHOP_PEDESTAL.LEVELS.forEach(tierInfo -> {
            if (tierInfo == null || tierInfo.TRADE_POOL == null) {
                return;
            }
            iskallia.vault.core.util.WeightedList<ShopPedestalConfig.ShopEntry> tier = tierInfo.TRADE_POOL;
            int minLevel = tierInfo.getLevel();
            double totalWeight = tier.getTotalWeight();
            List<ItemStack> offers = new ArrayList<>();
            tier.forEach((offerInfo, weight) -> {
                if (offerInfo == null || offerInfo.OFFER == null || offerInfo.getCost() == null) {
                    return;
                }
                ItemStack currentOffer = offerInfo.OFFER;
                JustEnoughVH.recordMinLevel(JustEnoughVH.SHOP_PEDESTAL_ITEMS, currentOffer.getItem().getRegistryName(), minLevel);
                offers.add(formatItemStack(currentOffer, offerInfo.getCost().getMin(),
                        offerInfo.getCost().getMax(), weight, totalWeight, currentOffer.getCount()));
            });
            lootInfo.addAll(LabeledLootInfo.pages(offers, new TextComponent("Level " + minLevel + "+"), null));
        });
        return lootInfo;
    }

    public static List<LabeledLootInfo> getBlackMarketLoot() {
        JustEnoughVH.BLACK_MARKET_ITEMS.clear();
        JustEnoughVH.OMEGA_BLACK_MARKET_ITEMS.clear();
        List<LabeledLootInfo> lootInfo = new ArrayList<>();

        if (ModConfigs.SOUL_SHARD != null && ModConfigs.SOUL_SHARD.getTrades() != null) {
            List<SoulShardConfig.Trades> sortedTrades = ModConfigs.SOUL_SHARD.getTrades().stream()
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt(SoulShardConfig.Trades::getMinLevel))
                    .toList();
            for (SoulShardConfig.Trades b : sortedTrades) {
                if (b.getShardTrades() == null) {
                    continue;
                }
                int minLevel = b.getMinLevel();
                int randomPrice = b.getShardTradePrice();
                List<ItemStack> shardTrades = new ArrayList<>();
                AtomicInteger totalWeight = new AtomicInteger();
                b.getShardTrades().forEach(d -> totalWeight.addAndGet(d.weight));
                b.getShardTrades().forEach(c -> {
                    if (c.value == null || c.value.getItemEntry() == null) {
                        return;
                    }
                    ItemStack currentTrade = c.value.getItemEntry().createItemStack();
                    JustEnoughVH.recordMinLevel(JustEnoughVH.BLACK_MARKET_ITEMS, currentTrade.getItem().getRegistryName(), minLevel);
                    shardTrades.add(formatItemStack(currentTrade, c.value.getMinPrice(),
                            c.value.getMaxPrice(), c.weight, totalWeight.get(), c.value.getItemEntry().AMOUNT));
                });
                lootInfo.addAll(LabeledLootInfo.pages(shardTrades,
                        new TextComponent("Common Slot: Level " + minLevel + "+"),
                        new TextComponent("Soul Trade Price: " + randomPrice)));
            }
        }

        if (ModConfigs.OMEGA_SOUL_SHARD != null && ModConfigs.OMEGA_SOUL_SHARD.getTrades() != null) {
            List<OmegaSoulShardConfig.Trades> sortedOmegaTrades = ModConfigs.OMEGA_SOUL_SHARD.getTrades().stream()
                    .filter(Objects::nonNull)
                    .sorted(Comparator.comparingInt(OmegaSoulShardConfig.Trades::getMinLevel))
                    .toList();
            for (OmegaSoulShardConfig.Trades b : sortedOmegaTrades) {
                if (b.getShardTrades() == null) {
                    continue;
                }
                int minLevel = b.getMinLevel();
                List<ItemStack> shardTrades = new ArrayList<>();
                AtomicInteger totalWeight = new AtomicInteger();
                b.getShardTrades().forEach(d -> totalWeight.addAndGet(d.weight));
                b.getShardTrades().forEach(c -> {
                    if (c.value == null || c.value.getItemEntry() == null) {
                        return;
                    }
                    ItemStack currentTrade = c.value.getItem();
                    JustEnoughVH.recordMinLevel(JustEnoughVH.OMEGA_BLACK_MARKET_ITEMS, currentTrade.getItem().getRegistryName(), minLevel);
                    shardTrades.add(formatItemStack(currentTrade, c.value.getMinPrice(),
                            c.value.getMaxPrice(), c.weight, totalWeight.get(), c.value.getItemEntry().AMOUNT));
                });
                lootInfo.addAll(LabeledLootInfo.pages(shardTrades,
                        new TextComponent("Omega Slot: Level " + minLevel + "+"),
                        null));
            }
        }
        return lootInfo;
    }

    public static List<LabeledLootInfo> getModBoxLoot() {
        if (ModConfigs.MOD_BOX == null || ModConfigs.MOD_BOX.POOL == null) {
            return List.of();
        }
        List<LabeledLootInfo> lootInfo = new ArrayList<>();
        ModConfigs.MOD_BOX.POOL.forEach((mod, k) -> {
            if (k == null || k.entries == null) {
                return;
            }
            AtomicInteger totalWeight = new AtomicInteger();
            List<ItemStack> results = new ArrayList<>();
            k.entries.forEach(d -> totalWeight.addAndGet(d.weight));
            k.entries.forEach(c -> {
                if (c.value == null) {
                    return;
                }
                results.add(formatItemStack(c.value.generateItemStack(), c.value.amountMin,
                        c.value.amountMax, c.weight, totalWeight.get()));
            });
            lootInfo.addAll(LabeledLootInfo.pages(results,
                    new TextComponent("Mod: " + mod),
                    new TextComponent("Weight: " + k.weight)));
        });
        return lootInfo;
    }

    public static List<LabeledLootInfo> getBountyRewards() {
        return BountyRewardsProvider.getBountyRewards();
    }

    public static List<LabeledLootInfo> getAltarIngredients() {
        if (ModConfigs.VAULT_ALTAR_INGREDIENTS == null || ModConfigs.VAULT_ALTAR_INGREDIENTS.getLEVELS() == null) {
            return List.of();
        }
        List<LabeledLootInfo> toReturn = new ArrayList<>();
        TreeMap<Integer, List<LabeledLootInfo>> lootInfo = new TreeMap<>();
        ModConfigs.VAULT_ALTAR_INGREDIENTS.getLEVELS().forEach((minLevel, entry) -> {
            if (entry == null) {
                return;
            }
            List<LabeledLootInfo> pool = new ArrayList<>();
            entry.forEach((slot, rewards) -> {
                if (rewards == null) {
                    return;
                }
                record ValidAltarEntry(List<ItemStack> items, IntRangeEntry amount, int weight) {
                }
                List<ValidAltarEntry> validEntries = new ArrayList<>();
                int totalWeight = 0;
                for (WeightedList.Entry<AltarIngredientEntry> stack : rewards) {
                    if (stack == null || stack.value == null || stack.value.amount == null || stack.weight <= 0) {
                        continue;
                    }
                    List<ItemStack> resolvedItems = stack.value.getItems();
                    if (resolvedItems == null || resolvedItems.isEmpty()) {
                        continue;
                    }
                    List<ItemStack> nonEmpty = new ArrayList<>(resolvedItems.size());
                    for (ItemStack itemStack : resolvedItems) {
                        if (itemStack != null && !itemStack.isEmpty()) {
                            nonEmpty.add(itemStack);
                        }
                    }
                    if (nonEmpty.isEmpty()) {
                        continue;
                    }
                    validEntries.add(new ValidAltarEntry(nonEmpty, stack.value.amount, stack.weight));
                    totalWeight += stack.weight;
                }

                List<List<ItemStack>> results = new ArrayList<>(validEntries.size());
                for (ValidAltarEntry valid : validEntries) {
                    List<ItemStack> stacks = new ArrayList<>(valid.items().size());
                    for (ItemStack stackInGroup : valid.items()) {
                        stacks.add(formatItemStack(stackInGroup, valid.amount().getMin(),
                                valid.amount().getMax(), valid.weight(), totalWeight));
                    }
                    results.add(stacks);
                }
                pool.addAll(LabeledLootInfo.pagesFromGroups(results,
                        new TextComponent("Reward Pool: " + slot + " Level: " + minLevel + "+"), null));
            });
            lootInfo.put(minLevel, pool);
        });
        lootInfo.forEach((i, n) -> toReturn.addAll(n));
        return toReturn;
    }

    public static List<LabeledLootInfo> getMaterialBoxLoot() {
        if (ModConfigs.MATERIAL_BOX == null || ModConfigs.MATERIAL_BOX.LEVELS == null) {
            return List.of();
        }
        List<LabeledLootInfo> toReturn = new ArrayList<>();
        TreeMap<Integer, List<LabeledLootInfo>> lootInfo = new TreeMap<>();
        ModConfigs.MATERIAL_BOX.LEVELS.forEach(levelEntry -> {
            if (levelEntry == null || levelEntry.pool == null) {
                return;
            }
            AtomicInteger totalWeight = new AtomicInteger();
            List<List<ItemStack>> results = new ArrayList<>();
            levelEntry.pool.forEach(stack -> totalWeight.addAndGet(stack.weight));
            levelEntry.pool.forEach((group, weight) -> {
                if (group == null || group.entries == null) {
                    return;
                }
                List<ItemStack> stacks = new ArrayList<>();
                for (ProductEntry stackInGroup : group.entries) {
                    stacks.add(formatItemStack(stackInGroup.generateItemStack(), stackInGroup.amountMin,
                            stackInGroup.amountMax, weight.intValue(), totalWeight.get()));
                }
                if (!stacks.isEmpty()) {
                    results.add(stacks);
                }
            });
            lootInfo.put(levelEntry.getLevel(), LabeledLootInfo.pagesFromGroups(
                    results, new TextComponent("Level: " + levelEntry.level + "+"), null));
        });
        lootInfo.forEach((i, n) -> toReturn.addAll(n));
        return toReturn;
    }

    public static List<RecyclerRecipe> getRecyclerRecipes() {
        if (ModConfigs.VAULT_RECYCLER == null || ModConfigs.VAULT_RECYCLER.recyclingOutput == null) {
            return List.of();
        }
        List<RecyclerRecipe> toReturn = new ArrayList<>();
        VaultRecyclerConfig config = ModConfigs.VAULT_RECYCLER;
        Map<ResourceLocation, VaultRecyclerConfig.RecyclerOutput> output = config.recyclingOutput;
        VaultRecyclerConfig.RecyclerOutput gearOutput = output.get(VaultMod.id("gear"));

        if (gearOutput != null) {
            for (VaultGearRarity rarity : VaultGearRarity.values()) {
                if (rarity.equals(VaultGearRarity.UNIQUE) || rarity.equals(VaultGearRarity.SPECIAL)) {
                    continue;
                }
                List<ItemStack> pieceStack = generatePieceStack(rarity, false);
                List<List<ItemStack>> outputs = List.of(
                        addLoreToRecyclerOutput(gearOutput.getMainOutput(), rarity, false),
                        addLoreToRecyclerOutput(gearOutput.getExtraOutput1(), rarity, false),
                        addLoreToRecyclerOutput(gearOutput.getExtraOutput2(), rarity, false)
                );
                toReturn.add(new RecyclerRecipe(pieceStack, outputs));
            }

            for (VaultGearRarity rarity : VaultGearRarity.values()) {
                if (rarity.equals(VaultGearRarity.UNIQUE) || rarity.equals(VaultGearRarity.SPECIAL)) {
                    continue;
                }
                List<ItemStack> pieceStack = generatePieceStack(rarity, true);
                List<List<ItemStack>> outputsLegend = List.of(
                        addLoreToRecyclerOutput(gearOutput.getMainOutput(), rarity, true),
                        addLoreToRecyclerOutput(gearOutput.getExtraOutput1(), rarity, true),
                        addLoreToRecyclerOutput(gearOutput.getExtraOutput2(), rarity, true)
                );
                toReturn.add(new RecyclerRecipe(pieceStack, outputsLegend));
            }
        }

        ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
        ITag<Item> vaultGearTag = tagManager != null ? tagManager.getTag(ModItemTags.VAULT_GEAR) : null;
        for (Map.Entry<ResourceLocation, VaultRecyclerConfig.RecyclerOutput> recEntry : output.entrySet()) {
            if (recEntry.getKey().equals(VaultMod.id("gear"))) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(recEntry.getKey());
            if (item instanceof RecyclableItem recItem && (vaultGearTag == null || !vaultGearTag.contains(item))) {
                VaultRecyclerConfig.RecyclerOutput itemOutput = recItem.getOutput(new ItemStack(item));
                if (itemOutput == null) {
                    continue;
                }
                toReturn.add(getRecyclerRecipe(new ItemStack(item), itemOutput));
            }
        }

        return toReturn;
    }

    public static RecyclerRecipe getRecyclerRecipe(ItemStack input, VaultRecyclerConfig.RecyclerOutput output) {
        return new RecyclerRecipe(List.of(input), List.of(
                addLoreToRecyclerOutput(output.getMainOutput()),
                addLoreToRecyclerOutput(output.getExtraOutput1()),
                addLoreToRecyclerOutput(output.getExtraOutput2())));
    }

    public static List<ItemStack> addLoreToRecyclerOutput(@Nullable ChanceItemStackEntry entry) {
        return addLoreToRecyclerOutput(entry, null, false);
    }

    public static List<ItemStack> addLoreToRecyclerOutput(@Nullable ChanceItemStackEntry entry, @Nullable VaultGearRarity rarity, boolean legendary) {
        if (entry == null) {
            return List.of();
        }
        List<RecyclerDisplayEntry> displayEntries = new ArrayList<>();

        if (rarity != null && entry instanceof ConditionalChanceItemStackEntry ccise) {
            ChanceItemStackEntry nonCrafted = resolveConditionalEntry(ccise, rarity, false, legendary);
            ChanceItemStackEntry crafted = resolveConditionalEntry(ccise, rarity, true, legendary);
            List<ChanceItemStackEntry> resolvedList = new ArrayList<>(2);
            if (nonCrafted != null) {
                resolvedList.add(nonCrafted);
            }
            if (crafted != null && crafted != nonCrafted) {
                resolvedList.add(crafted);
            }
            for (ChanceItemStackEntry resolved : resolvedList) {
                boolean isDefault = resolved == ccise || resolved == ccise.getDefaultOutput();
                addRecyclerDisplayEntry(displayEntries, resolved, isDefault ? rarity : null);
            }
        } else {
            addRecyclerDisplayEntry(displayEntries, entry, rarity);
        }

        List<ItemStack> out = new ArrayList<>(displayEntries.size());
        for (RecyclerDisplayEntry display : displayEntries) {
            ItemStack outStack = display.stack();
            CompoundTag nbt = outStack.getOrCreateTagElement("display");
            ListTag list = nbt.getList("Lore", 8);
            MutableComponent chanceLabel = new TextComponent("Chance: ");
            chanceLabel.append(String.format(Locale.ROOT, "%.0f%%", display.chance() * 100f));
            list.add(StringTag.valueOf(Component.Serializer.toJson(chanceLabel.withStyle(ChatFormatting.YELLOW))));

            if (display.minCount() != display.maxCount()) {
                MutableComponent countLabel = new TextComponent("Count: ");
                countLabel.append(display.minCount() + " - " + display.maxCount());
                list.add(StringTag.valueOf(Component.Serializer.toJson(countLabel)));
            }
            nbt.put("Lore", list);
            out.add(outStack);
        }

        return out;
    }

    private static void addRecyclerDisplayEntry(
            List<RecyclerDisplayEntry> out,
            ChanceItemStackEntry entry,
            @Nullable VaultGearRarity rarityForBonus
    ) {
        ItemStack stack = entry.getMatchingStack();
        float chance = entry.getChance();
        if (rarityForBonus != null && chance < 1f && ModConfigs.VAULT_RECYCLER != null) {
            chance = Math.min(1f, chance + ModConfigs.VAULT_RECYCLER.getAdditionalOutputRarityChance(rarityForBonus));
        }
        if (stack != null && !stack.isEmpty() && chance > 0f) {
            out.add(new RecyclerDisplayEntry(stack.copy(), Math.min(1f, chance), entry.getMinCount(), entry.getMaxCount()));
        }
    }

    private static ChanceItemStackEntry resolveConditionalEntry(
            ConditionalChanceItemStackEntry ccise,
            VaultGearRarity rarity,
            boolean crafted,
            boolean legendary
    ) {
        try {
            ChanceItemStackEntry resolved = ccise.resolve(rarity, crafted, legendary);
            return resolved != null ? resolved : ccise.getDefaultOutput();
        } catch (NullPointerException e) {
            return ccise.getDefaultOutput();
        }
    }

    public static List<ItemStack> generatePieceStack(VaultGearRarity rarity, boolean legendary) {
        ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
        if (tagManager == null) {
            return List.of();
        }
        List<ItemStack> toReturn = new ArrayList<>();
        ITag<Item> vaultGear = tagManager.getTag(ModItemTags.VAULT_GEAR);

        String rollType = capitalizeWords(rarity.toString().toLowerCase(Locale.ROOT));
        for (Item gear : vaultGear) {
            ItemStack itemStack = new ItemStack(gear);
            AttributeGearData data = AttributeGearData.read(itemStack);
            data.createOrReplaceAttributeValue(ModGearAttributes.GEAR_ROLL_TYPE, rollType);
            data.createOrReplaceAttributeValue(ModGearAttributes.IS_LEGENDARY, legendary);
            data.write(itemStack);
            toReturn.add(itemStack);
        }

        return toReturn;
    }

    protected static List<LabeledLootInfo> getChallengeActionLoot() {
        if (ModConfigs.CHALLENGE_ACTIONS == null || ModConfigs.CHALLENGE_ACTIONS.values == null) {
            return List.of();
        }
        List<LabeledLootInfo> lootInfo = new ArrayList<>();
        Map<String, ChallengeAction<?>> raidValues = ModConfigs.CHALLENGE_ACTIONS.values;

        for (var rv : raidValues.entrySet()) {
            if (rv.getValue() == null) {
                continue;
            }
            String lootTableName = capitalizeWords(rv.getKey().replace("_", " "));
            ChallengeAction.Config config = rv.getValue().getConfig();
            if (config instanceof PoolChallengeAction.Config poolConfig && poolConfig.pools != null) {
                LevelEntryList<LevelPool> pools = poolConfig.pools;
                for (LevelPool levelPool : pools) {
                    if (levelPool == null || levelPool.pool == null) {
                        continue;
                    }
                    List<ItemStack> rewardItems = getFromChallengeActionPool(levelPool.pool);
                    lootInfo.addAll(LabeledLootInfo.pages(rewardItems,
                            new TextComponent(lootTableName + " - Level: " + levelPool.getLevel() + "+"), null));
                }
            }
        }

        return lootInfo;
    }

    protected static List<ItemStack> getFromChallengeActionPool(iskallia.vault.core.util.WeightedList<ChallengeAction<?>> pool) {
        List<ItemStack> loot = new ArrayList<>();
        double total = pool.getTotalWeight();
        pool.forEach((action, weight) -> {
            if (action != null) {
                loot.add(createChallengeActionStack(action, weight, total, new HashSet<>()));
            }
        });
        return loot;
    }

    protected static ItemStack createChallengeActionStack(ChallengeAction<?> challengeAction, double weight, double totalWeight) {
        return createChallengeActionStack(challengeAction, weight, totalWeight, new HashSet<>());
    }

    private static ItemStack createChallengeActionStack(@Nullable ChallengeAction<?> challengeAction, double weight, double totalWeight, Set<String> visitedRefs) {
        if (challengeAction == null || challengeAction.getConfig() == null) {
            return unsupportedChallengeStack(weight, totalWeight);
        }
        ChallengeAction.Config config = challengeAction.getConfig();
        if (config instanceof ReferenceChallengeAction.Config refConfig) {
            if (refConfig.path == null || !visitedRefs.add(refConfig.path) || ModConfigs.CHALLENGE_ACTIONS == null || ModConfigs.CHALLENGE_ACTIONS.values == null) {
                return unsupportedChallengeStack(weight, totalWeight);
            }
            ChallengeAction<?> target = ModConfigs.CHALLENGE_ACTIONS.values.get(refConfig.path);
            return target != null
                    ? createChallengeActionStack(target, weight, totalWeight, visitedRefs)
                    : unsupportedChallengeStack(weight, totalWeight);
        }

        if (config instanceof FloatingItemRewardChallengeAction.Config floatConfig) {
            ItemStack item = floatConfig.item != null ? floatConfig.item : ItemStack.EMPTY;
            ItemStack is = formatItemStack(item, item.getCount(), item.getCount(), weight, totalWeight);
            if (floatConfig.name != null) {
                is.setHoverName(new TextComponent(floatConfig.name));
            }
            return is;
        }

        if (config instanceof TileRewardChallengeAction.Config tileConfig) {
            Block block = Blocks.BARRIER;
            BlockState state = tileConfig.tile != null ? tileConfig.tile.getState().asWhole().orElse(null) : null;
            if (state != null) {
                block = state.getBlock();
                if (block == ModBlocks.PLACEHOLDER) {
                    PlaceholderBlock.Type type = state.getValue(PlaceholderBlock.TYPE);
                    switch (type) {
                        case LIVING_CHEST, LIVING_CHEST_GUARANTEED, LIVING_CHEST_WATERLOGGED -> block = ModBlocks.LIVING_CHEST;
                        case ORNATE_CHEST, ORNATE_CHEST_GUARANTEED, ORNATE_CHEST_WATERLOGGED -> block = ModBlocks.ORNATE_CHEST;
                        case GILDED_CHEST, GILDED_CHEST_GUARANTEED, GILDED_CHEST_WATERLOGGED -> block = ModBlocks.GILDED_CHEST;
                        case WOODEN_CHEST, WOODEN_CHEST_GUARANTEED, WOODEN_CHEST_WATERLOGGED -> block = ModBlocks.WOODEN_CHEST;
                        case COIN_STACKS, COIN_STACKS_GUARANTEED, COIN_STACKS_WATERLOGGED -> block = ModBlocks.COIN_PILE;
                        case ORE -> block = ModBlocks.LARIMAR_ORE;
                        default -> { /* keep barrier */ }
                    }
                }
            }
            ItemStack is = formatItemStack(block.asItem().getDefaultInstance(), tileConfig.count, tileConfig.count, weight, totalWeight);
            if (tileConfig.name != null) {
                is.setHoverName(new TextComponent(tileConfig.name));
            }
            return is;
        }

        if (config instanceof VanillaAttributeChallengeAction.Config vaca) {
            if (vaca.operation == null || vaca.amount == null || vaca.amount.isEmpty()) {
                return unsupportedChallengeStack(weight, totalWeight);
            }
            AttributeModifier.Operation operation = vaca.operation;
            double amount = vaca.amount.get(0).getMin();
            String name = vaca.name;
            Attribute attribute = vaca.attribute;
            int textColor = vaca.textColor;
            Component prefix = new TextComponent(switch (operation) {
                case ADDITION -> String.format(Locale.ROOT, "%+.0f", amount);
                case MULTIPLY_BASE -> String.format(Locale.ROOT, "%+.0f%%", amount * 100.0);
                case MULTIPLY_TOTAL -> "\u00d7" + (1.0 + amount);
            });
            MutableComponent text = new TextComponent("").append(prefix);
            if (name == null) {
                if (attribute != null) {
                    Component suffix = new TranslatableComponent(attribute.getDescriptionId());
                    text = text.append(" Mob ").append(suffix);
                } else {
                    text = text.append(" Mob Attribute");
                }
            } else {
                text = text.append(" ").append(new TextComponent(name));
            }
            MutableComponent hover = text.setStyle(Style.EMPTY.withColor(textColor));

            ItemStack is = formatItemStack(PotionUtils.setPotion(new ItemStack(Items.POTION), Potions.EMPTY), 1, 1, weight, totalWeight);
            is.setHoverName(hover);
            return is;
        }

        return unsupportedChallengeStack(weight, totalWeight);
    }

    private static ItemStack unsupportedChallengeStack(double weight, double totalWeight) {
        ItemStack is = formatItemStack(Blocks.BARRIER.asItem().getDefaultInstance(), 1, 1, weight, totalWeight);
        is.setHoverName(new TextComponent("ERR - UNSUPPORTED"));
        return is;
    }

    protected static List<LabeledLootInfo> getChampionLoot() {
        if (ModConfigs.LOOT_TABLES == null || ModConfigs.LOOT_TABLES.LEVELS == null) {
            return List.of();
        }
        List<LabeledLootInfo> lootInfos = new ArrayList<>();
        String lastTable = null;
        for (LegacyLootTablesConfig.Level lvlEntry : ModConfigs.LOOT_TABLES.LEVELS) {
            if (lvlEntry == null || lvlEntry.CHAMPION == null) {
                continue;
            }
            LootTableKey key = VaultRegistry.LOOT_TABLE.getKey(lvlEntry.CHAMPION);
            if (key == null) {
                continue;
            }
            LootTable lootTable = key.get(Version.latest());
            if (lootTable == null) {
                continue;
            }
            if (lastTable != null && lastTable.equals(lootTable.getPath())) {
                continue;
            }
            lastTable = lootTable.getPath();
            lootInfos.addAll(LabeledLootInfo.pages(
                    processLegacyLootTable(lootTable),
                    new TextComponent("Level " + lvlEntry.getLevel() + "+"),
                    null));
        }

        return lootInfos;
    }

    protected static List<LabeledLootInfo> getDragonGoblinDrops() {
        List<LabeledLootInfo> lootInfos = new ArrayList<>();
        for (var goblinInfo : getGoblinInfoFromPalette("the_vault:dragon/base").entrySet()) {
            ResourceLocation lootTableId = ResourceLocation.tryParse(goblinInfo.getValue());
            if (lootTableId == null) {
                continue;
            }
            LootTableKey tableKey = VaultRegistry.LOOT_TABLE.getKey(lootTableId);
            if (tableKey == null) {
                continue;
            }
            LootTable lootTable = tableKey.get(Version.latest());
            if (lootTable == null) {
                continue;
            }
            TextComponent typeComponent = new TextComponent(goblinInfo.getKey());
            Integer goblinColor = resolveGoblinColour(goblinInfo.getKey());
            if (goblinColor != null) {
                typeComponent.withStyle(Style.EMPTY.withColor(goblinColor));
            }

            Component label = new TextComponent("Goblin Type: ").append(typeComponent);
            lootInfos.addAll(LabeledLootInfo.pages(processLegacyLootTable(lootTable), label, null));
        }

        return lootInfos;
    }

    /** Returns GoblinType => goblin drop loot table key mapping. */
    private static Map<String, String> getGoblinInfoFromPalette(String paletteId) {
        PaletteKey key = VaultRegistry.PALETTE.getKey(paletteId);
        if (key == null) {
            return Collections.emptyMap();
        }
        Palette palette = key.get(Version.latest());
        if (palette == null || palette.getTileProcessors() == null) {
            return Collections.emptyMap();
        }
        LinkedHashMap<String, String> goblins = new LinkedHashMap<>();
        for (TileProcessor tp : palette.getTileProcessors()) {
            collectGoblins(tp, goblins);
        }
        return goblins;
    }

    private static void collectGoblins(@Nullable TileProcessor tp, Map<String, String> goblins) {
        if (tp == null) {
            return;
        }
        if (tp instanceof LeveledTileProcessor leveled) {
            Map<Integer, TileProcessor> levels = leveled.getLevels();
            if (levels != null) {
                for (TileProcessor child : levels.values()) {
                    collectGoblins(child, goblins);
                }
            }
        } else if (tp instanceof WeightedTileProcessor wtp && wtp.getOutput() != null) {
            for (PartialTile outputTile : wtp.getOutput().keySet()) {
                PartialCompoundNbt partialOutputNbt = outputTile.getEntity();
                if (partialOutputNbt == null) {
                    continue;
                }
                CompoundTag outputNbt = partialOutputNbt.asWhole().orElse(null);
                if (outputNbt == null) {
                    continue;
                }
                ListTag variantList = outputNbt.getList("goblinVariants", Tag.TAG_COMPOUND);
                for (int i = 0; i < variantList.size(); i++) {
                    CompoundTag variant = variantList.getCompound(i).getCompound("variant");
                    String goblinType = variant.getCompound("entityNbt").getString("GoblinType");
                    String lootTable = variant.getString("dropLootTable");
                    if (!goblinType.isEmpty() && !lootTable.isEmpty()) {
                        goblins.put(goblinType, lootTable);
                    }
                }
            }
        }
    }

    protected static List<LabeledLootInfo> getRoyaleLoot() {
        if (ModConfigs.ROYALE_LOOT == null || ModConfigs.ROYALE_LOOT.presets == null) {
            return List.of();
        }
        List<LabeledLootInfo> lootInfos = new ArrayList<>();
        ModConfigs.ROYALE_LOOT.presets.forEach((lootTableId, weight) -> {
            if (lootTableId == null) {
                return;
            }
            LootTableKey tableKey = VaultRegistry.LOOT_TABLE.getKey(lootTableId);
            if (tableKey == null) {
                return;
            }
            LootTable lootTable = tableKey.get(Version.latest());
            if (lootTable == null) {
                return;
            }
            String name = capitalizeWords(lootTableId.getPath().replace("_", " "));
            lootInfos.addAll(LabeledLootInfo.pages(processLegacyLootTable(lootTable), new TextComponent(name), null));
        });

        return lootInfos;
    }

    private static List<ItemStack> processLootTableEntry(LootTable.Entry entry, @Nullable String rollText) {
        if (entry == null || entry.getPool() == null) {
            return List.of();
        }
        return processLootPool(entry.getPool(), rollText, 1d, new HashSet<>());
    }

    private static List<ItemStack> processLootPool(LootPool pool, @Nullable String rollText, double weightMultiplier, Set<ResourceLocation> visitedPools) {
        List<ItemStack> stacks = new ArrayList<>();
        iskallia.vault.core.util.WeightedList<Object> children = pool.getChildren();
        if (children == null) {
            return stacks;
        }
        double totalWeight = children.getTotalWeight();
        if (totalWeight <= 0.0) {
            return stacks;
        }
        for (Map.Entry<Object, Double> entry : children.entrySet()) {
            Object k = entry.getKey();
            Double weightObj = entry.getValue();
            double weight = weightObj != null ? weightObj : 0.0;
            if (k instanceof LootPool lootpool) {
                stacks.addAll(processLootPool(lootpool, rollText, weightMultiplier * (weight / totalWeight), visitedPools));
            } else if (k instanceof ItemLootEntry lootEntry) {
                ItemStack is = new ItemStack(lootEntry.getItem());
                CompoundTag nbt = lootEntry.getNbt();
                if (nbt != null) {
                    is.setTag(nbt.copy());
                }
                int minCount = lootEntry.getCount() != null ? lootEntry.getCount().getMin() : 1;
                int maxCount = lootEntry.getCount() != null ? lootEntry.getCount().getMax() : 1;
                is = formatItemStack(is, minCount, maxCount, weightMultiplier * weight, totalWeight, null, rollText);
                stacks.add(is);
            } else if (k instanceof ReferenceLootEntry refEntry) {
                LootPoolKey refKey = refEntry.getReference();
                ResourceLocation refId = refEntry.getReferenceId();
                if (refKey != null) {
                    ResourceLocation cycleId = refId != null ? refId : refKey.getId();
                    if (cycleId == null || visitedPools.add(cycleId)) {
                        try {
                            LootPool refPool = refKey.get(Version.latest());
                            if (refPool != null) {
                                stacks.addAll(processLootPool(refPool, rollText, weightMultiplier * (weight / totalWeight), visitedPools));
                            }
                        } finally {
                            if (cycleId != null) {
                                visitedPools.remove(cycleId);
                            }
                        }
                    }
                }
            } else if (k instanceof CrystalLootEntry) {
                stacks.add(formatItemStack(new ItemStack(ModItems.VAULT_CRYSTAL), 1, 1, weightMultiplier * weight, totalWeight, null, rollText));
            }
        }
        return stacks;
    }

    static List<ItemStack> processLegacyLootTable(LootTable table) {
        if (table == null || table.getEntries() == null) {
            return List.of();
        }
        List<ItemStack> itemStacks = new ArrayList<>();
        int idx = 1;
        for (LootTable.Entry entry : table.getEntries()) {
            if (entry == null || entry.getRoll() == null) {
                continue;
            }
            String rollText = "Roll #" + idx + " ("
                    + (entry.getRoll().getMin() == entry.getRoll().getMax() ? "" : entry.getRoll().getMin() + "x-")
                    + entry.getRoll().getMax() + "x)";
            itemStacks.addAll(processLootTableEntry(entry, rollText));
            idx++;
        }
        return itemStacks;
    }

    protected static ItemStack formatItemStack(@Nullable ItemStack item, int amountMin, int amountMax, double weight, double totalWeight, @Nullable Integer amount) {
        return formatItemStack(item, amountMin, amountMax, weight, totalWeight, amount, null);
    }

    static ItemStack formatItemStack(@Nullable ItemStack item, int amountMin, int amountMax, double weight, double totalWeight, @Nullable Integer amount, @Nullable String rollText) {
        ItemStack result;
        if (item == null || item.isEmpty()) {
            result = new ItemStack(Items.BARRIER);
            result.setHoverName(new TextComponent("Nothing"));
        } else {
            result = item.copy();
        }
        int displayCount = amount == null ? amountMax : amount;
        result.setCount(Math.max(1, displayCount));

        CompoundTag nbt = result.getOrCreateTagElement("display");
        ListTag list = nbt.getList("Lore", 8);
        MutableComponent chanceLabel = new TextComponent("Chance: ");
        chanceLabel.append(BountyRangeHelper.formatChancePercent(weight, totalWeight));
        list.add(StringTag.valueOf(Component.Serializer.toJson(chanceLabel.withStyle(ChatFormatting.YELLOW))));
        if (amountMin != amountMax) {
            MutableComponent countLabel = new TextComponent(amount == null ? "Count: " : "Cost: ");
            countLabel.append(amountMin + " - " + amountMax);
            list.add(StringTag.valueOf(Component.Serializer.toJson(countLabel)));
        }
        if (rollText != null) {
            MutableComponent rollLabel = new TextComponent(rollText);
            list.add(StringTag.valueOf(Component.Serializer.toJson(rollLabel.withStyle(ChatFormatting.DARK_AQUA))));
        }
        nbt.put("Lore", list);
        return result;
    }

    static ItemStack formatItemStack(@Nullable ItemStack item, int amountMin, int amountMax, double weight, double totalWeight) {
        return formatItemStack(item, amountMin, amountMax, weight, totalWeight, null);
    }

    @Nullable
    private static Integer resolveGoblinColour(String goblinTypeName) {
        try {
            Class<?> enumClass = Class.forName("iskallia.vault.entity.entity.DragonTreasureGoblinEntity$GoblinType");
            Object enumValue = enumClass.getMethod("valueOf", String.class).invoke(null, goblinTypeName);
            Object colour = enumClass.getMethod("getColour").invoke(enumValue);
            return colour instanceof Integer i ? i : null;
        } catch (ReflectiveOperationException | IllegalArgumentException ignored) {
            return null;
        }
    }

    static String capitalizeWords(String input) {
        if (input == null || input.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder(input.length());
        boolean capitalizeNext = true;
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (Character.isWhitespace(ch)) {
                sb.append(ch);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                sb.append(Character.toTitleCase(ch));
                capitalizeNext = false;
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }
}

package dev.attackeight.just_enough_vh.jei;

import dev.attackeight.just_enough_vh.mixin.accessors.BountyBoardRewardsConfigAccessor;
import dev.attackeight.just_enough_vh.mixin.accessors.BountyEntryAccessor;
import iskallia.vault.config.bounty.BountyBoardConfig;
import iskallia.vault.config.bounty.BountyBoardRewardsConfig;
import iskallia.vault.gear.VaultGearRarity;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

final class BountyRewardsProvider {

    private BountyRewardsProvider() {
    }

    private record DisplayEntry(BountyBoardRewardsConfig.Entry entry, String normalizedType, ItemStack displayStack) {
    }

    static List<LabeledLootInfo> getBountyRewards() {
        if (ModConfigs.BOUNTY_BOARD_REWARDS == null) {
            return List.of();
        }
        Map<VaultGearRarity, List<BountyBoardRewardsConfig.Entry>> rewardsByRarity =
                ((BountyBoardRewardsConfigAccessor) ModConfigs.BOUNTY_BOARD_REWARDS).justEnoughVh$getRewardsByRarity();
        if (rewardsByRarity == null || rewardsByRarity.isEmpty()) {
            return List.of();
        }

        List<LabeledLootInfo> toReturn = new ArrayList<>();
        for (VaultGearRarity rarity : BountyBoardConfig.REWARD_RARITIES) {
            List<BountyBoardRewardsConfig.Entry> rawEntries = rewardsByRarity.get(rarity);
            if (rawEntries == null || rawEntries.isEmpty()) {
                continue;
            }

            List<DisplayEntry> displayEntries = new ArrayList<>(rawEntries.size());
            for (BountyBoardRewardsConfig.Entry entry : rawEntries) {
                if (entry == null || entry.getWeight() <= 0) {
                    continue;
                }
                String normalizedType = normalizeType(entry.getType());
                ItemStack resolved = resolveDisplayStack(entry, normalizedType);
                if (resolved.isEmpty()) {
                    continue;
                }
                displayEntries.add(new DisplayEntry(entry, normalizedType, resolved));
            }

            if (displayEntries.isEmpty()) {
                continue;
            }

            String rarityName = JEIRecipeProvider.capitalizeWords(rarity.name().toLowerCase(Locale.ROOT));
            List<BountyRangeHelper.TieredBracket<DisplayEntry>> tieredBrackets =
                    BountyRangeHelper.buildTieredBrackets(
                            displayEntries,
                            d -> ((BountyEntryAccessor) d.entry()).justEnoughVh$getMinLevel(),
                            d -> ((BountyEntryAccessor) d.entry()).justEnoughVh$getMaxLevel(),
                            d -> ((BountyEntryAccessor) d.entry()).justEnoughVh$getMinGreedTier(),
                            d -> d.entry().getWeight()
                    );

            for (BountyRangeHelper.TieredBracket<DisplayEntry> bracket : tieredBrackets) {
                List<ItemStack> stacks = new ArrayList<>(bracket.entries().size());
                int totalWeight = bracket.totalWeight();
                for (DisplayEntry item : bracket.entries()) {
                    BountyBoardRewardsConfig.Entry entry = item.entry();
                    String type = item.normalizedType();
                    int minAmount;
                    int maxAmount;
                    if (isSpecialRewardType(type)) {
                        minAmount = 1;
                        maxAmount = 1;
                    } else {
                        minAmount = Math.max(1, entry.getMinAmount());
                        maxAmount = Math.max(minAmount, entry.getMaxAmount());
                    }

                    String extraNote = entry.scalesWithGreedTier() ? "Scales with Greed Tier" : null;
                    ItemStack formatted = JEIRecipeProvider.formatItemStack(
                            item.displayStack(), minAmount, maxAmount, entry.getWeight(), totalWeight, null, extraNote);

                    if ("xp_burger".equals(type)) {
                        String xpNote = formatXpBurgerNote(entry.getMinAmount(), entry.getMaxAmount());
                        if (xpNote != null) {
                            appendLoreLine(formatted, new TextComponent(xpNote).withStyle(ChatFormatting.GREEN));
                        }
                    }
                    stacks.add(formatted);
                }

                Component title = new TextComponent(rarityName + " Bounty - " + bracket.range().format());
                String greedText = bracket.formatGreedSubtitle();
                Component subtitle = greedText != null
                        ? new TextComponent(greedText).withStyle(ChatFormatting.DARK_GRAY)
                        : null;
                toReturn.addAll(LabeledLootInfo.pages(stacks, title, subtitle));
            }
        }
        return toReturn;
    }

    static String normalizeType(@Nullable String rawType) {
        return rawType != null ? rawType.toLowerCase(Locale.ROOT) : "item";
    }

    static boolean isSpecialRewardType(String normalizedType) {
        return "random_etching".equals(normalizedType)
                || "xp_burger".equals(normalizedType)
                || "pool".equals(normalizedType);
    }

    @Nullable
    static String formatXpBurgerNote(int minXp, int maxXp) {
        if (minXp <= 0 && maxXp <= 0) {
            return null;
        }
        int clampedMin = Math.max(0, minXp);
        int clampedMax = Math.max(clampedMin, maxXp);
        return clampedMin == clampedMax ? "XP: " + clampedMin : "XP: " + clampedMin + " - " + clampedMax;
    }

    private static ItemStack resolveDisplayStack(BountyBoardRewardsConfig.Entry entry, String type) {
        return switch (type) {
            case "random_etching" -> {
                ItemStack stack = new ItemStack(ModItems.ETCHING);
                stack.setHoverName(new TextComponent("Random Etching"));
                yield stack;
            }
            case "xp_burger" -> {
                ItemStack stack = new ItemStack(ModItems.GREEDY_MEAL);
                stack.setHoverName(new TextComponent("XP Burger"));
                yield stack;
            }
            case "pool" -> {
                ItemStack stack = new ItemStack(Items.PAPER);
                String poolId = entry.getPoolId();
                String label = (poolId != null && !poolId.isEmpty())
                        ? "Reward Pool: " + JEIRecipeProvider.capitalizeWords(poolId.replace("_", " "))
                        : "Reward Pool";
                stack.setHoverName(new TextComponent(label));
                yield stack;
            }
            default -> {
                // Plain items and unknown types with a valid stack display that stack;
                // unknown types with no item cannot drop in game and are skipped.
                ItemStack stack = entry.getItemStack();
                yield stack != null ? stack : ItemStack.EMPTY;
            }
        };
    }

    private static void appendLoreLine(ItemStack stack, Component line) {
        CompoundTag nbt = stack.getOrCreateTagElement("display");
        ListTag list = nbt.getList("Lore", 8);
        list.add(StringTag.valueOf(Component.Serializer.toJson(line)));
        nbt.put("Lore", list);
    }
}

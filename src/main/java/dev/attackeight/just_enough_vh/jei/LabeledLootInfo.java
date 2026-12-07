package dev.attackeight.just_enough_vh.jei;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public record LabeledLootInfo(List<List<ItemStack>> itemStackList, Component label, @Nullable Component line2) {

    public static final int MAX_SLOTS = 54;

    public LabeledLootInfo(List<List<ItemStack>> itemStackList, Component label) {
        this(itemStackList, label, null);
    }

    public static LabeledLootInfo of(List<ItemStack> itemStackList, Component label, @Nullable Component label2) {
        List<List<ItemStack>> toUse = new ArrayList<>(itemStackList.size());
        for (ItemStack stack : itemStackList) {
            toUse.add(List.of(stack));
        }
        return new LabeledLootInfo(toUse, label, label2);
    }

    public static <T> List<List<T>> paginate(List<T> items, int pageSize) {
        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive: " + pageSize);
        }
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<List<T>> pages = new ArrayList<>((items.size() + pageSize - 1) / pageSize);
        for (int start = 0; start < items.size(); start += pageSize) {
            pages.add(new ArrayList<>(items.subList(start, Math.min(start + pageSize, items.size()))));
        }
        return pages;
    }

    public static List<LabeledLootInfo> pages(List<ItemStack> itemStackList, Component label, @Nullable Component line2) {
        if (itemStackList == null || itemStackList.isEmpty()) {
            return List.of();
        }
        List<List<ItemStack>> wrapped = new ArrayList<>(itemStackList.size());
        for (ItemStack stack : itemStackList) {
            wrapped.add(List.of(stack));
        }
        return pagesFromGroups(wrapped, label, line2);
    }

    public static List<LabeledLootInfo> pagesFromGroups(List<List<ItemStack>> itemStackGroups, Component label, @Nullable Component line2) {
        List<List<List<ItemStack>>> chunks = paginate(itemStackGroups, MAX_SLOTS);
        if (chunks.isEmpty()) {
            return List.of();
        }
        int totalPages = chunks.size();
        List<LabeledLootInfo> result = new ArrayList<>(totalPages);
        for (int i = 0; i < totalPages; i++) {
            Component pageLabel = totalPages > 1
                    ? label.copy().append(" (" + (i + 1) + "/" + totalPages + ")")
                    : label;
            result.add(new LabeledLootInfo(chunks.get(i), pageLabel, line2));
        }
        return result;
    }
}

package dev.attackeight.just_enough_vh.jei;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public record EggLootInfo(
        ItemStack eggStack,
        List<List<ItemStack>> dropStackList,
        Component label,
        @Nullable Component line2,
        boolean emptyPlaceholder
) {

    public static final int MAX_DROP_SLOTS = 42;

    public EggLootInfo(ItemStack eggStack, List<List<ItemStack>> dropStackList, Component label, @Nullable Component line2) {
        this(eggStack, dropStackList, label, line2, false);
    }

    public static EggLootInfo of(ItemStack eggStack, List<ItemStack> dropStackList, Component label, @Nullable Component line2) {
        return of(eggStack, dropStackList, label, line2, false);
    }

    private static EggLootInfo of(
            ItemStack eggStack,
            List<ItemStack> dropStackList,
            Component label,
            @Nullable Component line2,
            boolean emptyPlaceholder
    ) {
        List<List<ItemStack>> toUse = new ArrayList<>(dropStackList.size());
        for (ItemStack stack : dropStackList) {
            toUse.add(List.of(stack));
        }
        return new EggLootInfo(eggStack.copy(), toUse, label, line2, emptyPlaceholder);
    }

    public static List<EggLootInfo> pages(ItemStack eggStack, List<ItemStack> drops, String label, String sourceLabel) {
        Component line2 = new TextComponent(sourceLabel).withStyle(ChatFormatting.DARK_GRAY);
        if (drops == null || drops.isEmpty()) {
            ItemStack barrier = new ItemStack(Items.BARRIER);
            barrier.setHoverName(new TextComponent("No configured drops found"));
            return List.of(of(eggStack, List.of(barrier), new TextComponent(label), line2, true));
        }

        List<List<ItemStack>> chunks = LabeledLootInfo.paginate(drops, MAX_DROP_SLOTS);
        int pageCount = chunks.size();
        List<EggLootInfo> result = new ArrayList<>(pageCount);
        for (int i = 0; i < pageCount; i++) {
            result.add(of(eggStack, chunks.get(i), new TextComponent(formatPageLabel(label, i, pageCount)), line2, false));
        }
        return result;
    }

    static String formatPageLabel(String label, int pageIndex, int pageCount) {
        return pageCount <= 1 ? label : label + " (" + (pageIndex + 1) + "/" + pageCount + ")";
    }
}

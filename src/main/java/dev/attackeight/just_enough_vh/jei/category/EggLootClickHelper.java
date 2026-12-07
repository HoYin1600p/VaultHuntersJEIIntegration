package dev.attackeight.just_enough_vh.jei.category;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Optional;

public final class EggLootClickHelper {

    public static final int DROP_GRID_X = 37;
    public static final int DROP_GRID_Y = 1;
    public static final int DROP_COLUMNS = 7;
    public static final int DROP_ROWS = 6;
    public static final int SLOT_STRIDE = 18;
    public static final int SLOT_SIZE = 16;

    public record PanelBounds(double originX, double originY) {
    }

    public record PanelSlotHit(int panelIndex, int slotIndex) {
    }

    private EggLootClickHelper() {
    }

    public static String dropSlotName(int slotIndex) {
        return "egg_drop_" + slotIndex;
    }

    public static int findDropSlotIndex(double relMouseX, double relMouseY) {
        if (!Double.isFinite(relMouseX) || !Double.isFinite(relMouseY)) {
            return -1;
        }
        double dx = relMouseX - DROP_GRID_X;
        double dy = relMouseY - DROP_GRID_Y;
        if (dx < 0.0 || dy < 0.0) {
            return -1;
        }
        int col = (int) Math.floor(dx / SLOT_STRIDE);
        int row = (int) Math.floor(dy / SLOT_STRIDE);
        if (col < 0 || col >= DROP_COLUMNS || row < 0 || row >= DROP_ROWS) {
            return -1;
        }
        double inSlotX = dx - col * SLOT_STRIDE;
        double inSlotY = dy - row * SLOT_STRIDE;
        if (inSlotX < 0.0 || inSlotX >= SLOT_SIZE || inSlotY < 0.0 || inSlotY >= SLOT_SIZE) {
            return -1;
        }
        return row * DROP_COLUMNS + col;
    }

    public static Optional<PanelSlotHit> findPanelSlotHit(List<PanelBounds> panels, double mouseX, double mouseY) {
        for (int i = 0; i < panels.size(); i++) {
            PanelBounds panel = panels.get(i);
            int slotIndex = findDropSlotIndex(mouseX - panel.originX(), mouseY - panel.originY());
            if (slotIndex >= 0) {
                return Optional.of(new PanelSlotHit(i, slotIndex));
            }
        }
        return Optional.empty();
    }

    public static ItemStack cleanFocusStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        copy.setTag(stripSyntheticLootLore(copy.getTag()));
        return copy;
    }

    @Nullable
    public static CompoundTag stripSyntheticLootLore(@Nullable CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return null;
        }
        CompoundTag cleaned = tag.copy();
        if (cleaned.contains("display", Tag.TAG_COMPOUND)) {
            CompoundTag display = cleaned.getCompound("display");
            if (display.contains("Lore", Tag.TAG_LIST)) {
                ListTag lore = display.getList("Lore", Tag.TAG_STRING);
                ListTag kept = new ListTag();
                for (int i = 0; i < lore.size(); i++) {
                    String raw = lore.getString(i);
                    if (!isSyntheticLootLoreLine(raw)) {
                        kept.add(StringTag.valueOf(raw));
                    }
                }
                if (kept.isEmpty()) {
                    display.remove("Lore");
                } else {
                    display.put("Lore", kept);
                }
            }
            if (display.isEmpty()) {
                cleaned.remove("display");
            }
        }
        return cleaned.isEmpty() ? null : cleaned;
    }

    public static boolean isSyntheticLootLoreLine(String rawJson) {
        String text = rawJson;
        try {
            Component parsed = Component.Serializer.fromJson(rawJson);
            if (parsed != null) {
                text = parsed.getString();
            }
        } catch (RuntimeException ignored) {
        }
        return text.startsWith("Chance: ") || text.startsWith("Count: ") || text.startsWith("Cost: ");
    }
}

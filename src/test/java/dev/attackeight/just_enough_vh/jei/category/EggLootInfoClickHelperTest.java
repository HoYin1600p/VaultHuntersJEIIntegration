package dev.attackeight.just_enough_vh.jei.category;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class EggLootInfoClickHelperTest {

    @Test
    void findDropSlotIndexCoversAll42SlotsAndExcludesGapsAndInputSlot() {
        for (int row = 0; row < EggLootClickHelper.DROP_ROWS; row++) {
            for (int col = 0; col < EggLootClickHelper.DROP_COLUMNS; col++) {
                int expected = row * EggLootClickHelper.DROP_COLUMNS + col;
                int slotX = EggLootClickHelper.DROP_GRID_X + col * EggLootClickHelper.SLOT_STRIDE;
                int slotY = EggLootClickHelper.DROP_GRID_Y + row * EggLootClickHelper.SLOT_STRIDE;

                assertEquals(expected, EggLootClickHelper.findDropSlotIndex(slotX, slotY));
                assertEquals(expected, EggLootClickHelper.findDropSlotIndex(slotX + 8.0, slotY + 8.0));
                assertEquals(expected, EggLootClickHelper.findDropSlotIndex(slotX + 15.99, slotY + 15.99));

                // 2px padding right/below each 16x16 JEI slot is outside the slot rect.
                assertEquals(-1, EggLootClickHelper.findDropSlotIndex(slotX + 16.0, slotY + 8.0));
                assertEquals(-1, EggLootClickHelper.findDropSlotIndex(slotX + 17.5, slotY + 8.0));
                assertEquals(-1, EggLootClickHelper.findDropSlotIndex(slotX + 8.0, slotY + 16.0));
                assertEquals(-1, EggLootClickHelper.findDropSlotIndex(slotX + 8.0, slotY + 17.5));
            }
        }

        // Input egg slot at (1, 1) must not match the drop grid.
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(1.0, 1.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(8.0, 8.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(16.0, 16.0));

        // Outside drop grid and non-finite coordinates.
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(36.99, 1.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(37.0, 0.99));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(163.0, 1.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(37.0, 109.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(Double.NaN, 10.0));
        assertEquals(-1, EggLootClickHelper.findDropSlotIndex(50.0, Double.POSITIVE_INFINITY));
    }

    @Test
    void findPanelSlotHitResolvesAcrossMultipleRenderedPanels() {
        List<EggLootClickHelper.PanelBounds> panels = List.of(
                new EggLootClickHelper.PanelBounds(100.0, 50.0),
                new EggLootClickHelper.PanelBounds(100.0, 190.0)
        );

        // Panel 0, slot 0 -> (137, 51)
        assertEquals(
                Optional.of(new EggLootClickHelper.PanelSlotHit(0, 0)),
                EggLootClickHelper.findPanelSlotHit(panels, 140.0, 55.0));

        // Panel 1, slot 41 (col 6, row 5) -> (100 + 37 + 108, 190 + 1 + 90) = (245, 281)
        assertEquals(
                Optional.of(new EggLootClickHelper.PanelSlotHit(1, 41)),
                EggLootClickHelper.findPanelSlotHit(panels, 250.0, 285.0));

        // Input egg slot on panel 1 -> (101..116, 191..206) must not hit
        assertEquals(Optional.empty(), EggLootClickHelper.findPanelSlotHit(panels, 108.0, 198.0));

        // Outside both panels (e.g. JEI ingredient list or bookmarks)
        assertEquals(Optional.empty(), EggLootClickHelper.findPanelSlotHit(panels, 350.0, 120.0));
        assertEquals(Optional.empty(), EggLootClickHelper.findPanelSlotHit(panels, 10.0, 120.0));
    }

    @Test
    void stripSyntheticLootLoreRemovesChanceAndCountWithoutMutatingOriginal() {
        assertNull(EggLootClickHelper.stripSyntheticLootLore(null));
        assertNull(EggLootClickHelper.stripSyntheticLootLore(new CompoundTag()));

        CompoundTag onlySynthetic = new CompoundTag();
        CompoundTag display = new CompoundTag();
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Chance: 4.50%").withStyle(ChatFormatting.YELLOW))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Count: 1 - 3"))));
        display.put("Lore", lore);
        onlySynthetic.put("display", display);

        assertNull(EggLootClickHelper.stripSyntheticLootLore(onlySynthetic));
        // Original tag must not be mutated.
        assertEquals(2, onlySynthetic.getCompound("display").getList("Lore", Tag.TAG_STRING).size());
    }

    @Test
    void stripSyntheticLootLorePreservesSubtypeNbtAndCustomLore() {
        CompoundTag tag = new CompoundTag();
        CompoundTag entityTag = new CompoundTag();
        entityTag.putString("id", "minecraft:zombie");
        tag.put("EntityTag", entityTag);

        CompoundTag display = new CompoundTag();
        display.putString("Name", Component.Serializer.toJson(new TextComponent("Custom Egg")));
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Pack Lore Line"))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Chance: 12.5%").withStyle(ChatFormatting.YELLOW))));
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Cost: 2 - 4"))));
        display.put("Lore", lore);
        tag.put("display", display);

        CompoundTag cleaned = EggLootClickHelper.stripSyntheticLootLore(tag);
        assertNotNull(cleaned);
        assertEquals("minecraft:zombie", cleaned.getCompound("EntityTag").getString("id"));
        assertTrue(cleaned.contains("display", Tag.TAG_COMPOUND));
        assertTrue(cleaned.getCompound("display").contains("Name", Tag.TAG_STRING));
        ListTag keptLore = cleaned.getCompound("display").getList("Lore", Tag.TAG_STRING);
        assertEquals(1, keptLore.size());
        Component parsed = Component.Serializer.fromJson(keptLore.getString(0));
        assertNotNull(parsed);
        assertEquals("Pack Lore Line", parsed.getString());
    }

    @Test
    void stripSyntheticLootLoreRemovesEmptyDisplayWhenOnlySubtypeNbtRemains() {
        CompoundTag tag = new CompoundTag();
        CompoundTag entityTag = new CompoundTag();
        entityTag.putString("id", "the_vault:fighter");
        tag.put("EntityTag", entityTag);

        CompoundTag display = new CompoundTag();
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(new TextComponent("Chance: 1.00%").withStyle(ChatFormatting.YELLOW))));
        display.put("Lore", lore);
        tag.put("display", display);

        CompoundTag cleaned = EggLootClickHelper.stripSyntheticLootLore(tag);
        assertNotNull(cleaned);
        assertEquals("the_vault:fighter", cleaned.getCompound("EntityTag").getString("id"));
        assertFalse(cleaned.contains("display"));
    }
}

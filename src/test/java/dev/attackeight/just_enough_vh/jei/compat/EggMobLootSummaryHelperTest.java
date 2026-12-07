package dev.attackeight.just_enough_vh.jei.compat;

import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class EggMobLootSummaryHelperTest {

    @Test
    void aggregateDropsDeduplicatesEggsAndSortsByEggCountThenName() {
        List<EggMobLootSummaryHelper.SourceDrop<String, String>> sources = List.of(
                // Leather dropped by Cow and Mooshroom (2 eggs), with duplicate Cow entry from multiple MobEntry rows
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:leather", "Leather", "leather", "minecraft:cow_spawn_egg", "Cow Spawn Egg", "cow_egg"),
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:leather", "Leather", "leather", "minecraft:cow_spawn_egg", "Cow Spawn Egg", "cow_egg"),
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:leather", "Leather", "leather", "minecraft:mooshroom_spawn_egg", "Mooshroom Spawn Egg", "mooshroom_egg"),
                // Bone dropped by Skeleton, Stray, Wither Skeleton (3 eggs)
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:bone", "Bone", "bone", "minecraft:skeleton_spawn_egg", "Skeleton Spawn Egg", "skeleton_egg"),
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:bone", "Bone", "bone", "minecraft:stray_spawn_egg", "Stray Spawn Egg", "stray_egg"),
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:bone", "Bone", "bone", "minecraft:wither_skeleton_spawn_egg", "Wither Skeleton Spawn Egg", "wither_egg"),
                // Beef dropped by Cow and Mooshroom (2 eggs, alphabetically before Leather)
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:beef", "Raw Beef", "beef", "minecraft:cow_spawn_egg", "Cow Spawn Egg", "cow_egg"),
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:beef", "Raw Beef", "beef", "minecraft:mooshroom_spawn_egg", "Mooshroom Spawn Egg", "mooshroom_egg"),
                // Feather dropped by Chicken (1 egg)
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:feather", "Feather", "feather", "minecraft:chicken_spawn_egg", "Chicken Spawn Egg", "chicken_egg"),
                // Arrow dropped by Skeleton (1 egg, alphabetically before Feather)
                new EggMobLootSummaryHelper.SourceDrop<>("minecraft:arrow", "Arrow", "arrow", "minecraft:skeleton_spawn_egg", "Skeleton Spawn Egg", "skeleton_egg")
        );

        List<EggMobLootSummaryHelper.AggregatedDrop<String, String>> result = EggMobLootSummaryHelper.aggregateDrops(sources);
        assertEquals(5, result.size());

        // 3 eggs first
        assertEquals("minecraft:bone", result.get(0).dropKey());
        assertEquals(List.of("skeleton_egg", "stray_egg", "wither_egg"), result.get(0).droppingEggs());

        // 2 eggs next: Leather ("Leather") before Raw Beef ("Raw Beef")
        assertEquals("minecraft:leather", result.get(1).dropKey());
        assertEquals(List.of("cow_egg", "mooshroom_egg"), result.get(1).droppingEggs());
        assertEquals(List.of("Cow Spawn Egg", "Mooshroom Spawn Egg"), result.get(1).droppingEggNames());

        assertEquals("minecraft:beef", result.get(2).dropKey());
        assertEquals(List.of("cow_egg", "mooshroom_egg"), result.get(2).droppingEggs());

        // 1 egg last: Arrow before Feather
        assertEquals("minecraft:arrow", result.get(3).dropKey());
        assertEquals("minecraft:feather", result.get(4).dropKey());
    }

    @Test
    void paginateDropsSplitsAt42SlotsAndFormatsLabels() {
        List<Integer> exact42 = IntStream.range(0, 42).boxed().toList();
        List<List<Integer>> onePage = EggMobLootSummaryHelper.paginateDrops(exact42);
        assertEquals(1, onePage.size());
        assertEquals(42, onePage.get(0).size());
        assertEquals("Passive Mob Drops", EggMobLootSummaryHelper.formatPageLabel("Passive Mob Drops", 0, 1));

        List<Integer> eightyFive = IntStream.range(0, 85).boxed().toList();
        List<List<Integer>> threePages = EggMobLootSummaryHelper.paginateDrops(eightyFive);
        assertEquals(3, threePages.size());
        assertEquals(42, threePages.get(0).size());
        assertEquals(42, threePages.get(1).size());
        assertEquals(1, threePages.get(2).size());
        assertEquals("Vault Mob Drops (1/3)", EggMobLootSummaryHelper.formatPageLabel("Vault Mob Drops", 0, 3));
        assertEquals("Vault Mob Drops (3/3)", EggMobLootSummaryHelper.formatPageLabel("Vault Mob Drops", 2, 3));
    }

    @Test
    void formatDroppedByLineHandlesEmptyExactLimitAndTruncation() {
        assertEquals("", EggMobLootSummaryHelper.formatDroppedByLine(List.of()));
        assertEquals("", EggMobLootSummaryHelper.formatDroppedByLine(List.of("  ", "")));

        assertEquals(
                "Dropped by: Cow Spawn Egg, Mooshroom Spawn Egg",
                EggMobLootSummaryHelper.formatDroppedByLine(List.of("Cow Spawn Egg", "Mooshroom Spawn Egg")));

        List<String> fiveEggs = List.of("Egg 1", "Egg 2", "Egg 3", "Egg 4", "Egg 5");
        assertEquals(
                "Dropped by: Egg 1, Egg 2, Egg 3, Egg 4, Egg 5",
                EggMobLootSummaryHelper.formatDroppedByLine(fiveEggs));

        List<String> eightEggs = List.of("Egg 1", "Egg 2", "Egg 3", "Egg 4", "Egg 5", "Egg 6", "Egg 7", "Egg 8");
        assertEquals(
                "Dropped by: Egg 1, Egg 2, Egg 3, Egg 4, Egg 5 (+3 more)",
                EggMobLootSummaryHelper.formatDroppedByLine(eightEggs));
    }

    @Test
    void stripDisplayTagAndBuildStackKeyPreserveNonDisplayNbt() {
        assertNull(EggMobLootSummaryHelper.stripDisplayTag(null));
        assertNull(EggMobLootSummaryHelper.stripDisplayTag(new CompoundTag()));

        CompoundTag displayOnly = new CompoundTag();
        CompoundTag display = new CompoundTag();
        display.putString("Name", "{\"text\":\"Custom\"}");
        displayOnly.put("display", display);
        assertNull(EggMobLootSummaryHelper.stripDisplayTag(displayOnly));
        assertTrue(displayOnly.contains("display"));

        CompoundTag withPotionAndDisplay = new CompoundTag();
        withPotionAndDisplay.putString("Potion", "minecraft:healing");
        withPotionAndDisplay.put("display", display.copy());
        CompoundTag cleaned = EggMobLootSummaryHelper.stripDisplayTag(withPotionAndDisplay);
        assertNotNull(cleaned);
        assertEquals("minecraft:healing", cleaned.getString("Potion"));
        assertFalse(cleaned.contains("display"));
        assertTrue(withPotionAndDisplay.contains("display"));

        assertEquals("minecraft:bone", EggMobLootSummaryHelper.buildStackKey("minecraft:bone", null));
        String potionKey = EggMobLootSummaryHelper.buildStackKey("minecraft:potion", cleaned);
        assertTrue(potionKey.startsWith("minecraft:potion|"));
        assertTrue(potionKey.contains("minecraft:healing"));
    }

    @Test
    void buildUsesFocusSpecsEmitsCatalystOnlyPerDroppingEgg() {
        assertTrue(EggMobLootSummaryHelper.buildUsesFocusSpecs(List.of()).isEmpty());

        List<EggMobLootSummaryHelper.FocusSpec<String>> specs =
                EggMobLootSummaryHelper.buildUsesFocusSpecs(List.of("cow_egg", "mooshroom_egg"));
        assertEquals(2, specs.size());
        assertEquals(new EggMobLootSummaryHelper.FocusSpec<>(RecipeIngredientRole.CATALYST, "cow_egg"), specs.get(0));
        assertEquals(new EggMobLootSummaryHelper.FocusSpec<>(RecipeIngredientRole.CATALYST, "mooshroom_egg"), specs.get(1));
    }
}

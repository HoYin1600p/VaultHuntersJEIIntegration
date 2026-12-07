package dev.attackeight.just_enough_vh.jei;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class LabeledLootInfoPaginationTest {

    @Test
    void paginateZeroItemsReturnsEmpty() {
        assertTrue(LabeledLootInfo.paginate(List.of(), LabeledLootInfo.MAX_SLOTS).isEmpty());
    }

    @Test
    void paginateSingleItemReturnsOnePageOfOne() {
        List<List<Integer>> pages = LabeledLootInfo.paginate(List.of(1), LabeledLootInfo.MAX_SLOTS);
        assertEquals(1, pages.size());
        assertEquals(List.of(1), pages.get(0));
    }

    @Test
    void paginateExact54ItemsReturnsOneFullPage() {
        List<Integer> items = IntStream.range(0, 54).boxed().toList();
        List<List<Integer>> pages = LabeledLootInfo.paginate(items, LabeledLootInfo.MAX_SLOTS);
        assertEquals(1, pages.size());
        assertEquals(54, pages.get(0).size());
        assertEquals(0, pages.get(0).get(0));
        assertEquals(53, pages.get(0).get(53));
    }

    @Test
    void paginate55ItemsSplits54And1() {
        List<Integer> items = IntStream.range(0, 55).boxed().toList();
        List<List<Integer>> pages = LabeledLootInfo.paginate(items, LabeledLootInfo.MAX_SLOTS);
        assertEquals(2, pages.size());
        assertEquals(54, pages.get(0).size());
        assertEquals(1, pages.get(1).size());
        assertEquals(54, pages.get(1).get(0));
    }

    @Test
    void paginate108ItemsSplits54And54() {
        List<Integer> items = IntStream.range(0, 108).boxed().toList();
        List<List<Integer>> pages = LabeledLootInfo.paginate(items, LabeledLootInfo.MAX_SLOTS);
        assertEquals(2, pages.size());
        assertEquals(54, pages.get(0).size());
        assertEquals(54, pages.get(1).size());
    }

    @Test
    void paginate109ItemsSplits54And54And1() {
        List<Integer> items = IntStream.range(0, 109).boxed().toList();
        List<List<Integer>> pages = LabeledLootInfo.paginate(items, LabeledLootInfo.MAX_SLOTS);
        assertEquals(3, pages.size());
        assertEquals(54, pages.get(0).size());
        assertEquals(54, pages.get(1).size());
        assertEquals(1, pages.get(2).size());
        assertEquals(108, pages.get(2).get(0));
    }

    @Test
    void paginateRejectsNonPositivePageSize() {
        assertThrows(IllegalArgumentException.class, () -> LabeledLootInfo.paginate(List.of(1), 0));
        assertThrows(IllegalArgumentException.class, () -> LabeledLootInfo.paginate(List.of(1), -5));
    }

    @Test
    void eggDropSlotPaginationBoundaries() {
        assertEquals(42, EggLootInfo.MAX_DROP_SLOTS);
        assertTrue(LabeledLootInfo.paginate(List.of(), EggLootInfo.MAX_DROP_SLOTS).isEmpty());

        List<List<Integer>> exact42 = LabeledLootInfo.paginate(IntStream.range(0, 42).boxed().toList(), EggLootInfo.MAX_DROP_SLOTS);
        assertEquals(1, exact42.size());
        assertEquals(42, exact42.get(0).size());

        List<List<Integer>> fortyThree = LabeledLootInfo.paginate(IntStream.range(0, 43).boxed().toList(), EggLootInfo.MAX_DROP_SLOTS);
        assertEquals(2, fortyThree.size());
        assertEquals(42, fortyThree.get(0).size());
        assertEquals(1, fortyThree.get(1).size());
        assertEquals(42, fortyThree.get(1).get(0));

        List<List<Integer>> eightyFour = LabeledLootInfo.paginate(IntStream.range(0, 84).boxed().toList(), EggLootInfo.MAX_DROP_SLOTS);
        assertEquals(2, eightyFour.size());
        assertEquals(42, eightyFour.get(0).size());
        assertEquals(42, eightyFour.get(1).size());

        List<List<Integer>> eightyFive = LabeledLootInfo.paginate(IntStream.range(0, 85).boxed().toList(), EggLootInfo.MAX_DROP_SLOTS);
        assertEquals(3, eightyFive.size());
        assertEquals(42, eightyFive.get(0).size());
        assertEquals(42, eightyFive.get(1).size());
        assertEquals(1, eightyFive.get(2).size());

        assertEquals("Vault Hostile Egg", EggLootInfo.formatPageLabel("Vault Hostile Egg", 0, 1));
        assertEquals("Vault Hostile Egg (1/3)", EggLootInfo.formatPageLabel("Vault Hostile Egg", 0, 3));
        assertEquals("Vault Hostile Egg (3/3)", EggLootInfo.formatPageLabel("Vault Hostile Egg", 2, 3));
    }
}

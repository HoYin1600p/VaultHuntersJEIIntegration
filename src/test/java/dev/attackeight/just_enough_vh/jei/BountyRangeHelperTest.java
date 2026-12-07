package dev.attackeight.just_enough_vh.jei;

import dev.attackeight.just_enough_vh.jei.BountyRangeHelper.Bracket;
import dev.attackeight.just_enough_vh.jei.BountyRangeHelper.LevelRange;
import dev.attackeight.just_enough_vh.jei.BountyRangeHelper.TieredBracket;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;

class BountyRangeHelperTest {

    /**
     * Test reward entry whose equality is determined solely by reward identity (not level bounds),
     * so adjacent or gapped segments containing the same logical reward have equal active lists.
     */
    private static final class RewardEntry {
        final String id;
        final int minLevel;
        final int maxLevel;
        final int minGreedTier;
        final int weight;

        RewardEntry(String id, int minLevel, int maxLevel, int minGreedTier, int weight) {
            this.id = id;
            this.minLevel = minLevel;
            this.maxLevel = maxLevel;
            this.minGreedTier = minGreedTier;
            this.weight = weight;
        }

        RewardEntry(String id, int minLevel, int maxLevel) {
            this(id, minLevel, maxLevel, 0, 100);
        }

        int minLevel() {
            return minLevel;
        }

        int maxLevel() {
            return maxLevel;
        }

        int minGreedTier() {
            return minGreedTier;
        }

        int weight() {
            return weight;
        }

        @Override
        public boolean equals(Object o) {
            return o instanceof RewardEntry other && Objects.equals(this.id, other.id);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id);
        }
    }

    @Test
    void emptyEntriesProducesEmptyBrackets() {
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertTrue(brackets.isEmpty());
    }

    @Test
    void singleUnboundedRangeFormatsWithPlus() {
        RewardEntry a = new RewardEntry("a", 0, -1);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(a), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(1, brackets.size());
        assertEquals(new LevelRange(0, -1), brackets.get(0).range());
        assertEquals("Lv 0+", brackets.get(0).range().format());
        assertEquals(List.of(a), brackets.get(0).entries());
    }

    @Test
    void singleLevelRangeFormatsWithoutDash() {
        RewardEntry a = new RewardEntry("a", 25, 25);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(a), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(1, brackets.size());
        assertEquals("Lv 25", brackets.get(0).range().format());
    }

    @Test
    void mergesContiguousSegmentsWithEqualActiveEntries() {
        RewardEntry low = new RewardEntry("a", 0, 9);
        RewardEntry high = new RewardEntry("a", 10, 19);
        List<Bracket<RewardEntry>> merged = BountyRangeHelper.partitionAndMerge(
                List.of(low, high), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(1, merged.size());
        assertEquals(new LevelRange(0, 19), merged.get(0).range());
        assertEquals("Lv 0-19", merged.get(0).range().format());
        assertEquals(List.of(low), merged.get(0).entries());
    }

    @Test
    void mergesContiguousSegmentsAcrossNoOpBoundary() {
        RewardEntry full = new RewardEntry("full", 0, 29);
        RewardEntry emptyRange = new RewardEntry("inactive", 15, 10);
        List<Bracket<RewardEntry>> merged = BountyRangeHelper.partitionAndMerge(
                List.of(full, emptyRange), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(1, merged.size());
        assertEquals(new LevelRange(0, 29), merged.get(0).range());
        assertEquals(List.of(full), merged.get(0).entries());
    }

    @Test
    void neverMergesEqualEntriesAcrossEmptyLevelGap() {
        RewardEntry low = new RewardEntry("a", 0, 9);
        RewardEntry high = new RewardEntry("a", 30, 39);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(low, high), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(2, brackets.size());
        assertEquals(new LevelRange(0, 9), brackets.get(0).range());
        assertEquals("Lv 0-9", brackets.get(0).range().format());
        assertEquals(new LevelRange(30, 39), brackets.get(1).range());
        assertEquals("Lv 30-39", brackets.get(1).range().format());
    }

    @Test
    void neverMergesEqualEntriesSeparatedByDifferentBracket() {
        RewardEntry x = new RewardEntry("x", 0, 29);
        RewardEntry y = new RewardEntry("y", 10, 19);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(x, y), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(3, brackets.size());
        assertEquals("Lv 0-9", brackets.get(0).range().format());
        assertEquals(List.of(x), brackets.get(0).entries());
        assertEquals("Lv 10-19", brackets.get(1).range().format());
        assertEquals(List.of(x, y), brackets.get(1).entries());
        assertEquals("Lv 20-29", brackets.get(2).range().format());
        assertEquals(List.of(x), brackets.get(2).entries());
    }

    @Test
    void overlappingUnboundedAndBoundedSplitsCleanly() {
        RewardEntry always = new RewardEntry("always", 0, -1);
        RewardEntry mid = new RewardEntry("mid", 10, 49);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(always, mid), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(3, brackets.size());
        assertEquals("Lv 0-9", brackets.get(0).range().format());
        assertEquals("Lv 10-49", brackets.get(1).range().format());
        assertEquals("Lv 50+", brackets.get(2).range().format());
    }

    @Test
    void maxIntUpperBoundDoesNotOverflow() {
        RewardEntry entry = new RewardEntry("max", 10, Integer.MAX_VALUE);
        List<Bracket<RewardEntry>> brackets = BountyRangeHelper.partitionAndMerge(
                List.of(entry), RewardEntry::minLevel, RewardEntry::maxLevel);
        assertEquals(1, brackets.size());
        assertEquals(new LevelRange(10, -1), brackets.get(0).range());
        assertEquals("Lv 10+", brackets.get(0).range().format());
        assertEquals(List.of(entry), brackets.get(0).entries());
    }

    @Test
    void buildTieredBracketsSplitsBaseAtHigherTierOpenLevelAndLabelsOnlyAffectedRanges() {
        // Mirrors real VH3/VHR Epic bounty config:
        // Base pool weight = 5210 across Lv 0+, greed_chest_scroll (tier 1, lv 100+) = 360,
        // random_etching (tier 1, lv 100+) = 360.
        // Lv 0-99 has NO greed reward -> subtitle must be null (applies at all greed tiers).
        // Lv 100+ base pool -> subtitle "Greed Tier 0", totalWeight = 5210.
        // Lv 100+ tier 1 pool -> subtitle "Greed Tier 1+", totalWeight = 5930 (360 / 5930 = 6.07%).
        RewardEntry base = new RewardEntry("base_pool", 0, -1, 0, 5210);
        RewardEntry scroll = new RewardEntry("greed_chest_scroll", 100, -1, 1, 360);
        RewardEntry etching = new RewardEntry("random_etching", 100, -1, 1, 360);

        List<TieredBracket<RewardEntry>> brackets = BountyRangeHelper.buildTieredBrackets(
                List.of(base, scroll, etching),
                RewardEntry::minLevel,
                RewardEntry::maxLevel,
                RewardEntry::minGreedTier,
                RewardEntry::weight);

        assertEquals(3, brackets.size());

        TieredBracket<RewardEntry> baseLow = brackets.get(0);
        assertEquals(0, baseLow.greedTier());
        assertEquals("Lv 0-99", baseLow.range().format());
        assertNull(baseLow.formatGreedSubtitle());
        assertEquals(5210, baseLow.totalWeight());

        TieredBracket<RewardEntry> baseHigh = brackets.get(1);
        assertEquals(0, baseHigh.greedTier());
        assertEquals("Lv 100+", baseHigh.range().format());
        assertEquals("Greed Tier 0", baseHigh.formatGreedSubtitle());
        assertEquals(5210, baseHigh.totalWeight());

        TieredBracket<RewardEntry> tier1 = brackets.get(2);
        assertEquals(1, tier1.greedTier());
        assertEquals("Lv 100+", tier1.range().format());
        assertEquals("Greed Tier 1+", tier1.formatGreedSubtitle());
        assertEquals(5930, tier1.totalWeight());
        assertEquals(3, tier1.entries().size());
        assertEquals("6.07%", BountyRangeHelper.formatChancePercent(360, tier1.totalWeight()));
    }

    @Test
    void buildTieredBracketsOmitsSubtitleOnLowLevelEpicRangesWithoutGreedRewards() {
        // Explicit check for Opus Round 2 Nit #6: Epic Lv 0-19 and Lv 20-64 have no greed rewards -> null subtitle.
        RewardEntry early = new RewardEntry("early", 0, 19, 0, 500);
        RewardEntry mid = new RewardEntry("mid", 20, 64, 0, 600);
        RewardEntry late = new RewardEntry("late", 100, -1, 0, 5210);
        RewardEntry greed = new RewardEntry("greed_scroll", 100, -1, 1, 360);

        List<TieredBracket<RewardEntry>> brackets = BountyRangeHelper.buildTieredBrackets(
                List.of(early, mid, late, greed),
                RewardEntry::minLevel,
                RewardEntry::maxLevel,
                RewardEntry::minGreedTier,
                RewardEntry::weight);

        assertEquals(4, brackets.size());
        assertEquals("Lv 0-19", brackets.get(0).range().format());
        assertNull(brackets.get(0).formatGreedSubtitle());
        assertEquals("Lv 20-64", brackets.get(1).range().format());
        assertNull(brackets.get(1).formatGreedSubtitle());
        assertEquals("Lv 100+", brackets.get(2).range().format());
        assertEquals("Greed Tier 0", brackets.get(2).formatGreedSubtitle());
        assertEquals("Lv 100+", brackets.get(3).range().format());
        assertEquals("Greed Tier 1+", brackets.get(3).formatGreedSubtitle());
    }

    @Test
    void buildTieredBracketsPoolsCumulativeWeightsAcrossMultipleOmegaGreedTiers() {
        // Mirrors real VH3/VHR Omega bounty config:
        // Base = 3456 (tier 0, lv 0+), booster_pack = 360 (tier 6, lv 100+), greedy_star = 360 (tier 7, lv 100+).
        RewardEntry base = new RewardEntry("base_omega", 0, -1, 0, 3456);
        RewardEntry booster = new RewardEntry("booster_pack", 100, -1, 6, 360);
        RewardEntry star = new RewardEntry("greedy_star", 100, -1, 7, 360);
        RewardEntry zeroWeight = new RewardEntry("ignored", 0, -1, 0, 0);

        List<TieredBracket<RewardEntry>> brackets = BountyRangeHelper.buildTieredBrackets(
                List.of(base, booster, star, zeroWeight),
                RewardEntry::minLevel,
                RewardEntry::maxLevel,
                RewardEntry::minGreedTier,
                RewardEntry::weight);

        assertEquals(4, brackets.size());

        // Lv 0-99 has no greed rewards -> no greed subtitle
        assertEquals("Lv 0-99", brackets.get(0).range().format());
        assertNull(brackets.get(0).formatGreedSubtitle());
        assertEquals(3456, brackets.get(0).totalWeight());

        // Lv 100+ base pool applies below tier 6
        assertEquals("Lv 100+", brackets.get(1).range().format());
        assertEquals("Greed Tier 0-5", brackets.get(1).formatGreedSubtitle());
        assertEquals(3456, brackets.get(1).totalWeight());

        // Tier 6 total = 3816 (9.43%)
        assertEquals("Greed Tier 6", brackets.get(2).formatGreedSubtitle());
        assertEquals("Lv 100+", brackets.get(2).range().format());
        assertEquals(3816, brackets.get(2).totalWeight());
        assertEquals("9.43%", BountyRangeHelper.formatChancePercent(360, brackets.get(2).totalWeight()));

        // Tier 7+ total = 4176 (8.62%)
        assertEquals("Greed Tier 7+", brackets.get(3).formatGreedSubtitle());
        assertEquals("Lv 100+", brackets.get(3).range().format());
        assertEquals(4176, brackets.get(3).totalWeight());
        assertEquals("8.62%", BountyRangeHelper.formatChancePercent(360, brackets.get(3).totalWeight()));
    }

    @Test
    void buildTieredBracketsOmitsGreedSubtitleWhenNoGreedTiersExist() {
        RewardEntry base = new RewardEntry("common_item", 0, -1, 0, 100);
        List<TieredBracket<RewardEntry>> brackets = BountyRangeHelper.buildTieredBrackets(
                List.of(base),
                RewardEntry::minLevel,
                RewardEntry::maxLevel,
                RewardEntry::minGreedTier,
                RewardEntry::weight);
        assertEquals(1, brackets.size());
        assertNull(brackets.get(0).formatGreedSubtitle());
    }

    @Test
    void xpBurgerHelperFormatsXpRangeAndIdentifiesSpecialTypes() {
        assertTrue(BountyRewardsProvider.isSpecialRewardType("xp_burger"));
        assertTrue(BountyRewardsProvider.isSpecialRewardType("random_etching"));
        assertTrue(BountyRewardsProvider.isSpecialRewardType("pool"));
        assertFalse(BountyRewardsProvider.isSpecialRewardType("item"));
        assertFalse(BountyRewardsProvider.isSpecialRewardType("unknown_custom"));

        assertEquals("XP: 2000000 - 10000000", BountyRewardsProvider.formatXpBurgerNote(2_000_000, 10_000_000));
        assertEquals("XP: 5000", BountyRewardsProvider.formatXpBurgerNote(5000, 5000));
        assertEquals("XP: 5000", BountyRewardsProvider.formatXpBurgerNote(5000, 1000));
        assertNull(BountyRewardsProvider.formatXpBurgerNote(0, 0));
        assertNull(BountyRewardsProvider.formatXpBurgerNote(-1, 0));
    }

    @Test
    void formatChancePercentGuardsZeroAndNonFiniteWeights() {
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(5, 0));
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(5, -10));
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(0, 100));
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(-1, 100));
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(Double.NaN, 100));
        assertEquals("0.00%", BountyRangeHelper.formatChancePercent(10, Double.POSITIVE_INFINITY));
        assertEquals("25.00%", BountyRangeHelper.formatChancePercent(1, 4));
        assertEquals("100.00%", BountyRangeHelper.formatChancePercent(10, 10));
    }

    @Test
    void capitalizeWordsFormatsCleanly() {
        assertEquals("Common", JEIRecipeProvider.capitalizeWords("common"));
        assertEquals("Vault Champion Loot", JEIRecipeProvider.capitalizeWords("vault champion loot"));
        assertEquals("", JEIRecipeProvider.capitalizeWords(""));
        assertEquals("", JEIRecipeProvider.capitalizeWords(null));
    }
}

package dev.attackeight.just_enough_vh.jei;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;
import java.util.function.ToIntFunction;

public final class BountyRangeHelper {

    private BountyRangeHelper() {
    }

    public record LevelRange(int startLevel, int endLevel) {
        public String format() {
            if (endLevel < 0) {
                return "Lv " + startLevel + "+";
            }
            if (startLevel == endLevel) {
                return "Lv " + startLevel;
            }
            return "Lv " + startLevel + "-" + endLevel;
        }

        public boolean isContiguousWith(LevelRange next) {
            return this.endLevel >= 0 && this.endLevel + 1 == next.startLevel;
        }
    }

    public record Bracket<T>(LevelRange range, List<T> entries) {
    }

    public record TieredBracket<T>(
            int greedTier,
            @Nullable Integer nextGreedTier,
            LevelRange range,
            List<T> entries,
            int totalWeight
    ) {
        @Nullable
        public String formatGreedSubtitle() {
            if (greedTier <= 0) {
                if (nextGreedTier == null) {
                    return null;
                }
                int maxTier = nextGreedTier - 1;
                return maxTier <= 0 ? "Greed Tier 0" : "Greed Tier 0-" + maxTier;
            }
            if (nextGreedTier == null) {
                return "Greed Tier " + greedTier + "+";
            }
            int maxTier = nextGreedTier - 1;
            return maxTier <= greedTier ? "Greed Tier " + greedTier : "Greed Tier " + greedTier + "-" + maxTier;
        }
    }

    /**
     * Partitions entries into disjoint level segments and merges adjacent segments
     * ONLY when their active entry lists are equal AND their level ranges are strictly contiguous.
     */
    public static <T> List<Bracket<T>> partitionAndMerge(
            List<T> entries,
            ToIntFunction<T> minLevelFn,
            ToIntFunction<T> maxLevelFn
    ) {
        if (entries == null || entries.isEmpty()) {
            return List.of();
        }

        TreeSet<Integer> boundaries = collectBoundaries(entries, minLevelFn, maxLevelFn);
        List<Integer> points = new ArrayList<>(boundaries);
        List<Bracket<T>> merged = new ArrayList<>();

        for (int i = 0; i < points.size(); i++) {
            int start = points.get(i);
            int end = (i + 1 < points.size()) ? points.get(i + 1) - 1 : -1;

            List<T> active = activeAtLevel(entries, start, minLevelFn, maxLevelFn);
            if (active.isEmpty()) {
                continue;
            }

            LevelRange currentRange = new LevelRange(start, end);
            if (!merged.isEmpty()) {
                Bracket<T> previous = merged.get(merged.size() - 1);
                if (previous.range().isContiguousWith(currentRange) && previous.entries().equals(active)) {
                    merged.set(merged.size() - 1, new Bracket<>(
                            new LevelRange(previous.range().startLevel(), currentRange.endLevel()),
                            previous.entries()
                    ));
                    continue;
                }
            }
            merged.add(new Bracket<>(currentRange, active));
        }

        return merged;
    }

    /**
     * Builds cumulative greed-tier reward pools matching BountyScrollWriter.rollReward / Entry.isOpenFor.
     * For each distinct tier g (including 0 when base entries exist), pools all entries with minGreedTier <= g,
     * splits level ranges at both pool boundaries and higher-tier entry boundaries so each range carries
     * an accurate per-range nextGreedTier subtitle, merges only strictly contiguous equal segments with
     * identical nextGreedTier, and for g > 0 keeps only brackets containing at least one entry with minGreedTier == g.
     */
    public static <T> List<TieredBracket<T>> buildTieredBrackets(
            List<T> allEntries,
            ToIntFunction<T> minLevelFn,
            ToIntFunction<T> maxLevelFn,
            ToIntFunction<T> minGreedTierFn,
            ToIntFunction<T> weightFn
    ) {
        if (allEntries == null || allEntries.isEmpty()) {
            return List.of();
        }

        List<T> weightedEntries = new ArrayList<>(allEntries.size());
        TreeSet<Integer> tiers = new TreeSet<>();
        for (T entry : allEntries) {
            if (entry == null || weightFn.applyAsInt(entry) <= 0) {
                continue;
            }
            weightedEntries.add(entry);
            tiers.add(Math.max(0, minGreedTierFn.applyAsInt(entry)));
        }

        if (weightedEntries.isEmpty()) {
            return List.of();
        }

        // Boundaries across all weighted entries ensure every segment has a constant active set
        // of both current-tier and higher-tier entries.
        List<Integer> allPoints = new ArrayList<>(collectBoundaries(weightedEntries, minLevelFn, maxLevelFn));
        List<TieredBracket<T>> result = new ArrayList<>();

        for (int g : tiers) {
            List<T> cumulativePool = new ArrayList<>();
            List<T> higherTierEntries = new ArrayList<>();
            for (T entry : weightedEntries) {
                int entryTier = Math.max(0, minGreedTierFn.applyAsInt(entry));
                if (entryTier <= g) {
                    cumulativePool.add(entry);
                } else {
                    higherTierEntries.add(entry);
                }
            }

            List<TieredBracket<T>> tierBrackets = new ArrayList<>();
            for (int i = 0; i < allPoints.size(); i++) {
                int start = allPoints.get(i);
                int end = (i + 1 < allPoints.size()) ? allPoints.get(i + 1) - 1 : -1;

                List<T> active = activeAtLevel(cumulativePool, start, minLevelFn, maxLevelFn);
                if (active.isEmpty()) {
                    continue;
                }

                Integer nextTierAtLevel = lowestActiveTier(higherTierEntries, start, minLevelFn, maxLevelFn, minGreedTierFn);
                LevelRange currentRange = new LevelRange(start, end);

                if (!tierBrackets.isEmpty()) {
                    TieredBracket<T> previous = tierBrackets.get(tierBrackets.size() - 1);
                    if (previous.range().isContiguousWith(currentRange)
                            && previous.entries().equals(active)
                            && Objects.equals(previous.nextGreedTier(), nextTierAtLevel)) {
                        tierBrackets.set(tierBrackets.size() - 1, new TieredBracket<>(
                                g,
                                previous.nextGreedTier(),
                                new LevelRange(previous.range().startLevel(), currentRange.endLevel()),
                                previous.entries(),
                                previous.totalWeight()
                        ));
                        continue;
                    }
                }

                int totalWeight = 0;
                for (T entry : active) {
                    totalWeight += weightFn.applyAsInt(entry);
                }
                tierBrackets.add(new TieredBracket<>(g, nextTierAtLevel, currentRange, active, totalWeight));
            }

            for (TieredBracket<T> bracket : tierBrackets) {
                if (g > 0) {
                    boolean hasNewTierEntry = false;
                    for (T entry : bracket.entries()) {
                        if (Math.max(0, minGreedTierFn.applyAsInt(entry)) == g) {
                            hasNewTierEntry = true;
                            break;
                        }
                    }
                    if (!hasNewTierEntry) {
                        continue;
                    }
                }
                result.add(bracket);
            }
        }

        return result;
    }

    private static <T> TreeSet<Integer> collectBoundaries(
            List<T> entries,
            ToIntFunction<T> minLevelFn,
            ToIntFunction<T> maxLevelFn
    ) {
        TreeSet<Integer> boundaries = new TreeSet<>();
        for (T entry : entries) {
            int min = Math.max(0, minLevelFn.applyAsInt(entry));
            int max = maxLevelFn.applyAsInt(entry);
            boundaries.add(min);
            if (max >= 0 && max < Integer.MAX_VALUE) {
                boundaries.add(max + 1);
            }
        }
        return boundaries;
    }

    private static <T> List<T> activeAtLevel(
            List<T> entries,
            int level,
            ToIntFunction<T> minLevelFn,
            ToIntFunction<T> maxLevelFn
    ) {
        List<T> active = new ArrayList<>();
        for (T entry : entries) {
            int min = Math.max(0, minLevelFn.applyAsInt(entry));
            int max = maxLevelFn.applyAsInt(entry);
            if (level >= min && (max < 0 || level <= max)) {
                active.add(entry);
            }
        }
        return active;
    }

    @Nullable
    private static <T> Integer lowestActiveTier(
            List<T> higherTierEntries,
            int level,
            ToIntFunction<T> minLevelFn,
            ToIntFunction<T> maxLevelFn,
            ToIntFunction<T> minGreedTierFn
    ) {
        Integer lowest = null;
        for (T entry : higherTierEntries) {
            int min = Math.max(0, minLevelFn.applyAsInt(entry));
            int max = maxLevelFn.applyAsInt(entry);
            if (level >= min && (max < 0 || level <= max)) {
                int tier = Math.max(0, minGreedTierFn.applyAsInt(entry));
                if (lowest == null || tier < lowest) {
                    lowest = tier;
                }
            }
        }
        return lowest;
    }

    public static String formatChancePercent(double weight, double totalWeight) {
        if (totalWeight <= 0.0 || weight <= 0.0 || !Double.isFinite(weight) || !Double.isFinite(totalWeight)) {
            return "0.00%";
        }
        return String.format(Locale.ROOT, "%.2f%%", (weight / totalWeight) * 100.0);
    }
}

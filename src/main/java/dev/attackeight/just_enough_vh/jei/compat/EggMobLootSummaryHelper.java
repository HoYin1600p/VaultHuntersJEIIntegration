package dev.attackeight.just_enough_vh.jei.compat;

import dev.attackeight.just_enough_vh.jei.EggLootInfo;
import dev.attackeight.just_enough_vh.jei.LabeledLootInfo;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Pure aggregation, sorting, pagination, tooltip formatting, and click-focus helpers
 * for the optional JER "Egg Mob Loot Pools" summary pages.
 * Keeps zero references to {@code jeresources.*} or mod singletons so it is safe to unit test offline.
 */
public final class EggMobLootSummaryHelper {

    public static final int MAX_DROP_SLOTS = EggLootInfo.MAX_DROP_SLOTS;
    public static final int MAX_TOOLTIP_EGG_NAMES = 5;

    public record SourceDrop<D, E>(
            String dropKey,
            String dropSortName,
            D drop,
            String eggKey,
            String eggName,
            E egg
    ) {
    }

    public record AggregatedDrop<D, E>(
            String dropKey,
            String dropSortName,
            D drop,
            List<E> droppingEggs,
            List<String> droppingEggNames
    ) {
    }

    public record FocusSpec<E>(RecipeIngredientRole role, E egg) {
    }

    private EggMobLootSummaryHelper() {
    }

    @Nullable
    public static CompoundTag stripDisplayTag(@Nullable CompoundTag tag) {
        if (tag == null || tag.isEmpty()) {
            return null;
        }
        CompoundTag cleaned = tag.copy();
        cleaned.remove("display");
        return cleaned.isEmpty() ? null : cleaned;
    }

    public static String buildStackKey(String itemId, @Nullable CompoundTag nonDisplayTag) {
        if (nonDisplayTag == null || nonDisplayTag.isEmpty()) {
            return itemId;
        }
        return itemId + "|" + nonDisplayTag;
    }

    public static ItemStack cleanDropStack(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.setCount(1);
        copy.setTag(stripDisplayTag(copy.getTag()));
        return copy;
    }

    public static <D, E> List<AggregatedDrop<D, E>> aggregateDrops(List<SourceDrop<D, E>> sources) {
        if (sources == null || sources.isEmpty()) {
            return List.of();
        }
        Map<String, DropAccumulator<D, E>> grouped = new LinkedHashMap<>();
        for (SourceDrop<D, E> source : sources) {
            if (source == null || source.dropKey() == null || source.dropKey().isEmpty()
                    || source.drop() == null || source.eggKey() == null || source.eggKey().isEmpty()
                    || source.egg() == null) {
                continue;
            }
            DropAccumulator<D, E> acc = grouped.computeIfAbsent(
                    source.dropKey(),
                    key -> new DropAccumulator<>(
                            key,
                            source.dropSortName() != null ? source.dropSortName() : key,
                            source.drop()
                    )
            );
            acc.addEgg(source.eggKey(), source.eggName(), source.egg());
        }

        List<AggregatedDrop<D, E>> result = new ArrayList<>(grouped.size());
        for (DropAccumulator<D, E> acc : grouped.values()) {
            if (!acc.eggs.isEmpty()) {
                result.add(acc.build());
            }
        }
        result.sort(Comparator
                .<AggregatedDrop<D, E>>comparingInt(entry -> entry.droppingEggs().size()).reversed()
                .thenComparing(AggregatedDrop::dropSortName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(AggregatedDrop::dropKey));
        return result;
    }

    public static <T> List<List<T>> paginateDrops(List<T> drops) {
        return LabeledLootInfo.paginate(drops, MAX_DROP_SLOTS);
    }

    public static String formatPageLabel(String baseLabel, int pageIndex, int pageCount) {
        return pageCount <= 1 ? baseLabel : baseLabel + " (" + (pageIndex + 1) + "/" + pageCount + ")";
    }

    public static String formatDroppedByLine(List<String> eggNames) {
        return formatDroppedByLine(eggNames, MAX_TOOLTIP_EGG_NAMES);
    }

    public static String formatDroppedByLine(List<String> eggNames, int maxDisplayed) {
        if (eggNames == null || eggNames.isEmpty() || maxDisplayed <= 0) {
            return "";
        }
        List<String> valid = new ArrayList<>(eggNames.size());
        for (String name : eggNames) {
            if (name != null && !name.isBlank()) {
                valid.add(name);
            }
        }
        if (valid.isEmpty()) {
            return "";
        }
        if (valid.size() <= maxDisplayed) {
            return "Dropped by: " + String.join(", ", valid);
        }
        int remaining = valid.size() - maxDisplayed;
        return "Dropped by: " + String.join(", ", valid.subList(0, maxDisplayed)) + " (+" + remaining + " more)";
    }

    public static <E> List<FocusSpec<E>> buildUsesFocusSpecs(List<E> droppingEggs) {
        if (droppingEggs == null || droppingEggs.isEmpty()) {
            return List.of();
        }
        List<FocusSpec<E>> specs = new ArrayList<>(droppingEggs.size());
        for (E egg : droppingEggs) {
            if (egg == null) {
                continue;
            }
            specs.add(new FocusSpec<>(RecipeIngredientRole.CATALYST, egg));
        }
        return specs;
    }

    private static final class DropAccumulator<D, E> {
        private final String dropKey;
        private final String dropSortName;
        private final D drop;
        private final Set<String> seenEggKeys = new LinkedHashSet<>();
        private final List<E> eggs = new ArrayList<>();
        private final List<String> eggNames = new ArrayList<>();

        private DropAccumulator(String dropKey, String dropSortName, D drop) {
            this.dropKey = dropKey;
            this.dropSortName = dropSortName;
            this.drop = drop;
        }

        private void addEgg(String eggKey, @Nullable String eggName, E egg) {
            if (seenEggKeys.add(eggKey)) {
                eggs.add(egg);
                if (eggName != null && !eggName.isBlank()) {
                    eggNames.add(eggName);
                }
            }
        }

        private AggregatedDrop<D, E> build() {
            return new AggregatedDrop<>(
                    dropKey,
                    dropSortName,
                    drop,
                    List.copyOf(eggs),
                    List.copyOf(eggNames)
            );
        }
    }
}

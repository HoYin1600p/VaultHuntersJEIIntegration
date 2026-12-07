package dev.attackeight.just_enough_vh.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.attackeight.just_enough_vh.JustEnoughVH;
import iskallia.vault.gear.crafting.recipe.VaultForgeRecipe;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.task.ProgressConfiguredTask;
import iskallia.vault.task.Task;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public final class DeckCraftingCompat {

    @Nullable
    private static final Field DECK_CONFIG_FIELD = findDeckConfigField();

    private DeckCraftingCompat() {
    }

    @Nullable
    private static Field findDeckConfigField() {
        try {
            return ModConfigs.class.getField("DECK_CRAFTING_RECIPES");
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    public static boolean isAvailable() {
        return DECK_CONFIG_FIELD != null;
    }

    public static List<ForgeItem> getDeckRecipes() {
        if (DECK_CONFIG_FIELD == null) {
            return List.of();
        }
        List<ForgeItem> recipes = new ArrayList<>();
        try {
            Object config = DECK_CONFIG_FIELD.get(null);
            if (config == null) {
                return List.of();
            }
            Method getConfigRecipes = config.getClass().getMethod("getConfigRecipes");
            Object rawRecipes = getConfigRecipes.invoke(config);
            if (!(rawRecipes instanceof Collection<?> configRecipes)) {
                return List.of();
            }

            Method makeRecipeMethod = null;
            Method getDiscoveryTaskMethod = null;

            for (Object entry : configRecipes) {
                if (entry == null) {
                    continue;
                }
                if (makeRecipeMethod == null) {
                    makeRecipeMethod = entry.getClass().getMethod("makeRecipe");
                }
                if (getDiscoveryTaskMethod == null) {
                    getDiscoveryTaskMethod = entry.getClass().getMethod("getDiscoveryTask");
                }

                Object rawForgeRecipe = makeRecipeMethod.invoke(entry);
                if (!(rawForgeRecipe instanceof VaultForgeRecipe forgeRecipe)) {
                    continue;
                }
                ItemStack output = forgeRecipe.getDisplayOutput(100);
                if (output == null || output.isEmpty()) {
                    continue;
                }
                output = output.copy();

                Object rawTask = getDiscoveryTaskMethod.invoke(entry);
                if (rawTask instanceof Task task) {
                    appendDiscoveryTaskLore(output, task);
                }

                recipes.add(new ForgeItem(forgeRecipe.getInputs(), output));
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            JustEnoughVH.LOGGER.warn("Failed to load deck crafting recipes for JEI", e);
        }
        return recipes;
    }

    private static void appendDiscoveryTaskLore(ItemStack output, Task task) {
        if (task.getRenderer() == null) {
            return;
        }
        Optional<JsonObject> rendererJsonOpt = task.getRenderer().writeJson();
        if (rendererJsonOpt.isEmpty()) {
            return;
        }
        JsonElement titleElem = rendererJsonOpt.get().get("title");
        if (titleElem == null || !titleElem.isJsonObject()) {
            return;
        }
        JsonElement textElem = titleElem.getAsJsonObject().get("text");
        if (textElem == null || !textElem.isJsonPrimitive()) {
            return;
        }

        MutableComponent taskLabel = new TextComponent("Unlock Task: ");
        taskLabel.append(textElem.getAsString());

        if (task instanceof ProgressConfiguredTask<?, ?> pgt && pgt.getCounter() != null) {
            Optional<JsonObject> counterJsonOpt = pgt.getCounter().writeJson();
            if (counterJsonOpt.isPresent()) {
                JsonElement targetElem = counterJsonOpt.get().get("target");
                if (targetElem != null && targetElem.isJsonObject()) {
                    JsonElement countElem = targetElem.getAsJsonObject().get("count");
                    if (countElem != null && countElem.isJsonPrimitive()) {
                        taskLabel.append(" (" + countElem.getAsInt() + ")");
                    }
                }
            }
        }

        CompoundTag nbt = output.getOrCreateTagElement("display");
        ListTag list = nbt.getList("Lore", 8);
        list.add(StringTag.valueOf(Component.Serializer.toJson(taskLabel.withStyle(ChatFormatting.YELLOW))));
        nbt.put("Lore", list);
    }
}

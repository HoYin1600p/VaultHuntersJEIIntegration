package dev.attackeight.just_enough_vh.mixin;

import dev.attackeight.just_enough_vh.JustEnoughVH;
import iskallia.vault.integration.jei.IntegrationJEI;
import iskallia.vault.integration.jei.VaultRecyclerRecipeJEI;
import iskallia.vault.integration.jei.VaultRecyclerRecipeJEICategory;
import iskallia.vault.integration.jei.lootbox.WeightedListJEI;
import iskallia.vault.integration.jei.lootbox.WeightedListJEICategory;
import iskallia.vault.integration.jei.lootinfo.LootInfoGroupDefinition;
import iskallia.vault.integration.jei.materialbox.MaterialBoxJEI;
import iskallia.vault.integration.jei.materialbox.MaterialBoxJEICategory;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Mixin(value = IntegrationJEI.class, remap = false)
public class IntegrationJEIMixin {

    private static final String VAULT_NAMESPACE = "the_vault";
    private static final String EXOTIC_ALTAR_UID_PATH = "exotic_vault_altar_ingredients";

    @Redirect(method = "registerCategories", at = @At(value = "INVOKE", target = "Lmezz/jei/api/registration/IRecipeCategoryRegistration;addRecipeCategories([Lmezz/jei/api/recipe/category/IRecipeCategory;)V"))
    private void removeCats(IRecipeCategoryRegistration instance, IRecipeCategory<?>[] iRecipeCategories) {
        boolean replaceMaterialBox = JustEnoughVH.ModConfig.shouldShow();
        List<IRecipeCategory<?>> kept = new ArrayList<>(iRecipeCategories.length);
        for (IRecipeCategory<?> category : iRecipeCategories) {
            if (category instanceof WeightedListJEICategory && !isExoticAltar(category.getRecipeType())) {
                continue;
            }
            if (replaceMaterialBox && category instanceof MaterialBoxJEICategory) {
                continue;
            }
            if (category instanceof VaultRecyclerRecipeJEICategory) {
                continue;
            }
            kept.add(category);
        }
        if (!kept.isEmpty()) {
            instance.addRecipeCategories(kept.toArray(new IRecipeCategory<?>[0]));
        }
    }

    @Redirect(method = "registerRecipes", at = @At(value = "INVOKE", target = "Lmezz/jei/api/registration/IRecipeRegistration;addRecipes(Lmezz/jei/api/recipe/RecipeType;Ljava/util/List;)V"))
    private <T> void removeRecipes(IRecipeRegistration instance, RecipeType<T> tRecipeType, List<T> ts) {
        Class<?> recipeClass = tRecipeType.getRecipeClass();
        if (recipeClass.equals(WeightedListJEI.class) && !isExoticAltar(tRecipeType)) {
            return;
        }
        if (JustEnoughVH.ModConfig.shouldShow() && recipeClass.equals(MaterialBoxJEI.class)) {
            return;
        }
        if (recipeClass.equals(VaultRecyclerRecipeJEI.class)) {
            return;
        }
        instance.addRecipes(tRecipeType, ts);
    }

    @Redirect(method = "registerRecipeCatalysts", at = @At(value = "INVOKE", target = "Liskallia/vault/integration/jei/lootinfo/LootInfoGroupDefinitionRegistry;get()Ljava/util/Map;"))
    private Map<ResourceLocation, LootInfoGroupDefinition> removeLootInfoCatalysts() {
        return new HashMap<>();
    }

    @Redirect(method = "registerCategories", at = @At(value = "INVOKE", target = "Liskallia/vault/integration/jei/lootinfo/LootInfoGroupDefinitionRegistry;get()Ljava/util/Map;"))
    private Map<ResourceLocation, LootInfoGroupDefinition> removeLootInfoCategories() {
        return new HashMap<>();
    }

    @Redirect(method = "registerRecipes", at = @At(value = "INVOKE", target = "Liskallia/vault/integration/jei/lootinfo/LootInfoGroupDefinitionRegistry;get()Ljava/util/Map;"))
    private Map<ResourceLocation, LootInfoGroupDefinition> removeLootInfoRecipes() {
        return new HashMap<>();
    }

    private static boolean isExoticAltar(RecipeType<?> type) {
        return type != null
                && VAULT_NAMESPACE.equals(type.getUid().getNamespace())
                && EXOTIC_ALTAR_UID_PATH.equals(type.getUid().getPath());
    }
}

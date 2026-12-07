package dev.attackeight.just_enough_vh.mixin;

import dev.attackeight.just_enough_vh.JustEnoughVH;
import iskallia.vault.integration.jei.lootbox.WeightedListJEI;
import iskallia.vault.integration.jei.materialbox.MaterialBoxJEI;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeRegistration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "iskallia.vault.integration.jei.LevelFollowingRecipePages", remap = false)
public class LevelFollowingRecipePagesMixin {

    private static final String VAULT_NAMESPACE = "the_vault";
    private static final String EXOTIC_ALTAR_UID_PATH = "exotic_vault_altar_ingredients";

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private void skipSuppressedPages(IRecipeRegistration registration, int vaultLevel, RecipeType<?> type, CallbackInfo ci) {
        if (type == null || isExoticAltar(type)) {
            return;
        }
        Class<?> recipeClass = type.getRecipeClass();
        if (recipeClass.equals(WeightedListJEI.class)
                || (JustEnoughVH.ModConfig.shouldShow() && recipeClass.equals(MaterialBoxJEI.class))) {
            ci.cancel();
        }
    }

    private static boolean isExoticAltar(RecipeType<?> type) {
        return VAULT_NAMESPACE.equals(type.getUid().getNamespace())
                && EXOTIC_ALTAR_UID_PATH.equals(type.getUid().getPath());
    }
}

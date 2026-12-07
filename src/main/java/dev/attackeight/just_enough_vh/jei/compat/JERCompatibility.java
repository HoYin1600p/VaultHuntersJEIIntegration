package dev.attackeight.just_enough_vh.jei.compat;

import dev.attackeight.just_enough_vh.JustEnoughVH;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;

public final class JERCompatibility {

    private static final String JER_MOD_ID = "jeresources";

    private JERCompatibility() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded(JER_MOD_ID);
    }

    public static void registerEggMobDropCatalysts(IRecipeCatalystRegistration registration) {
        if (!isLoaded()) {
            return;
        }
        try {
            JERIntegration.registerEggMobDropCatalysts(registration);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.warn("Failed to register JER egg mob drop JEI catalysts", e);
        }
    }

    public static void registerEggMobDropCategories(IRecipeCategoryRegistration registration) {
        if (!isLoaded()) {
            return;
        }
        try {
            JERIntegration.registerEggMobDropCategories(registration);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.warn("Failed to register JER egg mob drop JEI category", e);
        }
    }

    public static void registerEggMobDrops(IRecipeRegistration registration) {
        if (!isLoaded()) {
            return;
        }
        try {
            JERIntegration.registerEggMobDrops(registration);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.warn("Failed to register JER egg mob drop JEI recipes", e);
        }
    }

    public static void beginEggMobLootScreenRender(@Nullable Screen screen) {
        if (!isLoaded()) {
            return;
        }
        try {
            JERIntegration.beginEggMobLootScreenRender(screen);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Failed to track JER egg mob loot render state", e);
        }
    }

    public static void onEggMobLootScreenOpen() {
        if (!isLoaded()) {
            return;
        }
        try {
            JERIntegration.onEggMobLootScreenOpen();
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Failed to reset JER egg mob loot screen state", e);
        }
    }

    public static boolean handleEggMobLootMouseClicked(Screen screen, double mouseX, double mouseY, int button) {
        if (!isLoaded()) {
            return false;
        }
        try {
            return JERIntegration.handleEggMobLootMouseClicked(screen, mouseX, mouseY, button);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Failed to handle JER egg mob loot click", e);
            return false;
        }
    }

    public static boolean handleEggMobLootMouseReleased(int button) {
        if (!isLoaded()) {
            return false;
        }
        try {
            return JERIntegration.handleEggMobLootMouseReleased(button);
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Failed to handle JER egg mob loot mouse release", e);
            return false;
        }
    }
}

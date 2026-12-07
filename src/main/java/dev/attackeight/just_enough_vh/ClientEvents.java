package dev.attackeight.just_enough_vh;

import dev.attackeight.just_enough_vh.jei.category.EggLootInfoRecipeCategory;
import dev.attackeight.just_enough_vh.jei.compat.JERCompatibility;
import iskallia.vault.gear.VaultGearState;
import iskallia.vault.gear.data.VaultGearData;
import iskallia.vault.gear.item.VaultGearItem;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ScreenOpenEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(value = Dist.CLIENT)
public class ClientEvents {

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void tooltipEvent(ItemTooltipEvent event) {
        ItemStack current = event.getItemStack();
        List<Component> tooltip = event.getToolTip();

        if (!current.isEmpty() && Screen.hasShiftDown()) {
            if (current.getItem() instanceof VaultGearItem) {
                VaultGearState state = VaultGearData.read(current).getState();
                if (state != VaultGearState.UNIDENTIFIED) {
                    return;
                }
            }
            ResourceLocation item = current.getItem().getRegistryName();
            if (item == null) {
                return;
            }
            Integer blackMarketLevel = JustEnoughVH.BLACK_MARKET_ITEMS.get(item);
            if (blackMarketLevel != null) {
                tooltip.add((new TextComponent("  - Black Market (Level: " + blackMarketLevel + "+)"))
                        .withStyle(ChatFormatting.GRAY));
            }
            Integer omegaBlackMarketLevel = JustEnoughVH.OMEGA_BLACK_MARKET_ITEMS.get(item);
            if (omegaBlackMarketLevel != null) {
                tooltip.add((new TextComponent("  - Omega Black Market (Level: " + omegaBlackMarketLevel + "+)"))
                        .withStyle(ChatFormatting.GRAY));
            }
            Integer shopPedestalLevel = JustEnoughVH.SHOP_PEDESTAL_ITEMS.get(item);
            if (shopPedestalLevel != null) {
                tooltip.add((new TextComponent("  - Shop Pedestal (Level: " + shopPedestalLevel + "+)"))
                        .withStyle(ChatFormatting.GRAY));
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrawScreenPre(ScreenEvent.DrawScreenEvent.Pre event) {
        EggLootInfoRecipeCategory.beginScreenRender(event.getScreen());
        JERCompatibility.beginEggMobLootScreenRender(event.getScreen());
    }

    @SubscribeEvent
    public static void onScreenOpen(ScreenOpenEvent event) {
        EggLootInfoRecipeCategory.onScreenOpen();
        JERCompatibility.onEggMobLootScreenOpen();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseClickedPre(ScreenEvent.MouseClickedEvent.Pre event) {
        if (EggLootInfoRecipeCategory.handleMouseClicked(
                event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())
                || JERCompatibility.handleEggMobLootMouseClicked(
                event.getScreen(), event.getMouseX(), event.getMouseY(), event.getButton())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseReleasedPre(ScreenEvent.MouseReleasedEvent.Pre event) {
        if (EggLootInfoRecipeCategory.handleMouseReleased(event.getButton())
                || JERCompatibility.handleEggMobLootMouseReleased(event.getButton())) {
            event.setCanceled(true);
        }
    }
}

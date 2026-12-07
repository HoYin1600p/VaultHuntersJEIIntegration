package dev.attackeight.just_enough_vh.jei.category;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.attackeight.just_enough_vh.jei.LabeledLootInfo;
import iskallia.vault.VaultMod;
import iskallia.vault.util.LootInitialization;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class LabeledLootInfoRecipeCategory implements IRecipeCategory<LabeledLootInfo> {

    private static final ResourceLocation TEXTURE = VaultMod.id("textures/gui/jei/loot_info.png");
    private static final int COLUMNS = 9;
    private static final int MAX_ROTATING_STACKS = 128;

    private final RecipeType<LabeledLootInfo> recipeType;
    private final IDrawable background;
    private final Component titleComponent;
    private final IDrawable icon;
    private final RecipeIngredientRole role;

    public LabeledLootInfoRecipeCategory(IGuiHelper guiHelper, RecipeType<LabeledLootInfo> recipeType, ItemStack icon, RecipeIngredientRole role) {
        this(guiHelper, recipeType, icon, icon.getItem().getName(icon), role);
    }

    public LabeledLootInfoRecipeCategory(IGuiHelper guiHelper, RecipeType<LabeledLootInfo> recipeType, ItemStack icon, Component titleComponent, RecipeIngredientRole role) {
        this.recipeType = recipeType;
        this.background = guiHelper.createDrawable(TEXTURE, 0, 0, 162, 108);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, icon);
        this.titleComponent = titleComponent;
        this.role = role;
    }

    @Override
    public Component getTitle() {
        return titleComponent;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public RecipeType<LabeledLootInfo> getRecipeType() {
        return recipeType;
    }

    @SuppressWarnings("removal")
    public ResourceLocation getUid() {
        return recipeType.getUid();
    }

    @SuppressWarnings("removal")
    public Class<? extends LabeledLootInfo> getRecipeClass() {
        return recipeType.getRecipeClass();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, LabeledLootInfo recipe, IFocusGroup focuses) {
        List<List<ItemStack>> itemList = recipe.itemStackList();
        int count = itemList.size();
        int visible = Math.min(count, LabeledLootInfo.MAX_SLOTS);

        for (int slot = 0; slot < visible; slot++) {
            List<ItemStack> slotStacks = new ArrayList<>();
            for (int idx = slot; idx < count && slotStacks.size() < MAX_ROTATING_STACKS; idx += LabeledLootInfo.MAX_SLOTS) {
                List<ItemStack> group = itemList.get(idx);
                if (group == null || group.isEmpty()) {
                    continue;
                }
                if (group.size() == 1) {
                    appendInitializedSingle(group.get(0), slotStacks);
                } else {
                    for (ItemStack entry : group) {
                        if (slotStacks.size() >= MAX_ROTATING_STACKS) {
                            break;
                        }
                        if (entry != null && !entry.isEmpty()) {
                            slotStacks.add(LootInitialization.initializeVaultLoot(entry.copy(), 0));
                        }
                    }
                }
            }
            if (slotStacks.isEmpty()) {
                ItemStack nothing = new ItemStack(Items.BARRIER);
                nothing.setHoverName(new TextComponent("Nothing"));
                slotStacks.add(nothing);
            }
            builder.addSlot(role, 1 + 18 * (slot % COLUMNS), 1 + 18 * (slot / COLUMNS)).addItemStacks(slotStacks);
        }
    }

    private static void appendInitializedSingle(ItemStack base, List<ItemStack> out) {
        if (base == null || base.isEmpty()) {
            return;
        }
        ItemStack initialized = LootInitialization.initializeVaultLoot(base.copy(), 0);
        if (ItemStack.matches(initialized, base)) {
            out.add(initialized);
            return;
        }
        out.add(initialized);
        for (int n = 1; n < 10 && out.size() < MAX_ROTATING_STACKS; n++) {
            out.add(LootInitialization.initializeVaultLoot(base.copy(), 0));
        }
    }

    @Override
    public void draw(LabeledLootInfo recipe, IRecipeSlotsView recipeSlotsView, PoseStack stack, double mouseX, double mouseY) {
        IRecipeCategory.super.draw(recipe, recipeSlotsView, stack, mouseX, mouseY);
        Minecraft minecraft = Minecraft.getInstance();
        int xPos = 0;
        int yPos = -(minecraft.font.lineHeight + 4);
        if (recipe.line2() != null) {
            minecraft.font.draw(stack, recipe.line2(), xPos, yPos, 0xFF000000);
            yPos -= minecraft.font.lineHeight + 2;
        }
        minecraft.font.draw(stack, recipe.label(), xPos, yPos, 0xFF000000);
    }
}

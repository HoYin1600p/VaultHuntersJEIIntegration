package dev.attackeight.just_enough_vh.jei.category;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector4f;
import dev.attackeight.just_enough_vh.jei.EggLootInfo;
import dev.attackeight.just_enough_vh.jei.TheVaultJEIPlugin;
import dev.attackeight.just_enough_vh.jei.compat.JERCompatibility;
import iskallia.vault.VaultMod;
import iskallia.vault.util.LootInitialization;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@MethodsReturnNonnullByDefault
@ParametersAreNonnullByDefault
public class EggLootInfoRecipeCategory implements IRecipeCategory<EggLootInfo> {

    private static final ResourceLocation TEXTURE = VaultMod.id("textures/gui/jei/loot_info.png");
    private static final int MAX_ROTATING_STACKS = 128;

    private static final List<RenderedPanel> RENDERED_PANELS = new ArrayList<>();
    @Nullable
    private static Screen renderedScreen;
    private static boolean suppressNextLeftRelease;

    private record RenderedPanel(double originX, double originY, EggLootInfo recipe, IRecipeSlotsView slotsView) {
    }

    private final RecipeType<EggLootInfo> recipeType;
    private final IDrawable background;
    private final Component titleComponent;
    private final IDrawable icon;

    public EggLootInfoRecipeCategory(IGuiHelper guiHelper, RecipeType<EggLootInfo> recipeType, ItemStack icon, Component titleComponent) {
        this.recipeType = recipeType;
        this.background = guiHelper.createDrawable(TEXTURE, 0, 0, 162, 108);
        this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, icon);
        this.titleComponent = titleComponent;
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
    public RecipeType<EggLootInfo> getRecipeType() {
        return recipeType;
    }

    @SuppressWarnings("removal")
    public ResourceLocation getUid() {
        return recipeType.getUid();
    }

    @SuppressWarnings("removal")
    public Class<? extends EggLootInfo> getRecipeClass() {
        return recipeType.getRecipeClass();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, EggLootInfo recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStacks(List.of(recipe.eggStack().copy()));

        RecipeIngredientRole dropRole = recipe.emptyPlaceholder()
                ? RecipeIngredientRole.RENDER_ONLY
                : RecipeIngredientRole.OUTPUT;

        List<List<ItemStack>> itemList = recipe.dropStackList();
        int count = itemList.size();
        int visible = Math.min(count, EggLootInfo.MAX_DROP_SLOTS);

        for (int slot = 0; slot < visible; slot++) {
            List<ItemStack> slotStacks = new ArrayList<>();
            for (int idx = slot; idx < count && slotStacks.size() < MAX_ROTATING_STACKS; idx += EggLootInfo.MAX_DROP_SLOTS) {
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
            int x = EggLootClickHelper.DROP_GRID_X + EggLootClickHelper.SLOT_STRIDE * (slot % EggLootClickHelper.DROP_COLUMNS);
            int y = EggLootClickHelper.DROP_GRID_Y + EggLootClickHelper.SLOT_STRIDE * (slot / EggLootClickHelper.DROP_COLUMNS);
            builder.addSlot(dropRole, x, y)
                    .setSlotName(EggLootClickHelper.dropSlotName(slot))
                    .addItemStacks(slotStacks);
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
    public void draw(EggLootInfo recipe, IRecipeSlotsView recipeSlotsView, PoseStack stack, double mouseX, double mouseY) {
        IRecipeCategory.super.draw(recipe, recipeSlotsView, stack, mouseX, mouseY);
        if (renderedScreen instanceof IRecipesGui) {
            Vector4f origin = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
            origin.transform(stack.last().pose());
            RENDERED_PANELS.add(new RenderedPanel(origin.x(), origin.y(), recipe, recipeSlotsView));
        }
        Minecraft minecraft = Minecraft.getInstance();
        int xPos = 0;
        int yPos = -(minecraft.font.lineHeight + 4);
        if (recipe.line2() != null) {
            minecraft.font.draw(stack, recipe.line2(), xPos, yPos, 0xFF000000);
            yPos -= minecraft.font.lineHeight + 2;
        }
        minecraft.font.draw(stack, recipe.label(), xPos, yPos, 0xFF000000);
    }

    public static void beginScreenRender(@Nullable Screen screen) {
        RENDERED_PANELS.clear();
        renderedScreen = screen;
    }

    public static void onScreenOpen() {
        RENDERED_PANELS.clear();
        renderedScreen = null;
        suppressNextLeftRelease = false;
    }

    /**
     * Intercepts plain left-clicks on egg drop slots in the unified "Egg Loot Pools" JEI page
     * before JEI's {@code FocusInputHandler} (registered at {@code EventPriority.NORMAL}) opens
     * "Show Recipes", opening mob-drop Uses ({@code CATALYST} when JER has a matching category,
     * falling back to {@code INPUT + CATALYST} otherwise) for the clicked egg instead.
     */
    public static boolean handleMouseClicked(Screen screen, double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (Screen.hasShiftDown() || Screen.hasControlDown() || Screen.hasAltDown()) {
            return false;
        }
        IJeiRuntime runtime = TheVaultJEIPlugin.getJeiRuntime();
        if (runtime == null || screen != runtime.getRecipesGui() || screen != renderedScreen || RENDERED_PANELS.isEmpty()) {
            return false;
        }

        List<EggLootClickHelper.PanelBounds> bounds = new ArrayList<>(RENDERED_PANELS.size());
        for (RenderedPanel panel : RENDERED_PANELS) {
            bounds.add(new EggLootClickHelper.PanelBounds(panel.originX(), panel.originY()));
        }
        Optional<EggLootClickHelper.PanelSlotHit> hitOpt = EggLootClickHelper.findPanelSlotHit(bounds, mouseX, mouseY);
        if (hitOpt.isEmpty()) {
            return false;
        }

        EggLootClickHelper.PanelSlotHit hit = hitOpt.get();
        RenderedPanel panel = RENDERED_PANELS.get(hit.panelIndex());
        if (panel.recipe().emptyPlaceholder()) {
            return false;
        }

        Optional<ItemStack> clickedOpt = panel.slotsView()
                .findSlotByName(EggLootClickHelper.dropSlotName(hit.slotIndex()))
                .flatMap(slotView -> slotView.getDisplayedIngredient(VanillaTypes.ITEM_STACK));
        if (clickedOpt.isEmpty()) {
            return false;
        }
        ItemStack clickedStack = clickedOpt.get();
        if (clickedStack.isEmpty() || clickedStack.is(Items.BARRIER)) {
            return false;
        }

        ItemStack focusStack = EggLootClickHelper.cleanFocusStack(clickedStack);
        IFocusFactory focusFactory = runtime.getJeiHelpers().getFocusFactory();
        IFocus<ItemStack> catalystFocus = focusFactory.createFocus(
                RecipeIngredientRole.CATALYST, VanillaTypes.ITEM_STACK, focusStack);
        List<IFocus<?>> catalystFocuses = List.of(catalystFocus);
        List<IFocus<?>> usesFocuses;
        if (JERCompatibility.isLoaded()
                && runtime.getRecipeManager()
                        .createRecipeCategoryLookup()
                        .limitFocus(catalystFocuses)
                        .get()
                        .findAny()
                        .isPresent()) {
            usesFocuses = catalystFocuses;
        } else {
            usesFocuses = List.of(
                    focusFactory.createFocus(RecipeIngredientRole.INPUT, VanillaTypes.ITEM_STACK, focusStack),
                    catalystFocus
            );
        }
        RENDERED_PANELS.clear();
        runtime.getRecipesGui().show(usesFocuses);
        suppressNextLeftRelease = true;
        return true;
    }

    public static boolean handleMouseReleased(int button) {
        if (suppressNextLeftRelease && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            suppressNextLeftRelease = false;
            return true;
        }
        return false;
    }
}

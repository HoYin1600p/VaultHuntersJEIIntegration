package dev.attackeight.just_enough_vh.jei.compat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Vector4f;
import dev.attackeight.just_enough_vh.JustEnoughVH;
import dev.attackeight.just_enough_vh.jei.EggLootInfo;
import dev.attackeight.just_enough_vh.jei.TheVaultJEIPlugin;
import dev.attackeight.just_enough_vh.jei.category.EggLootClickHelper;
import iskallia.vault.VaultMod;
import iskallia.vault.config.entry.vending.ProductEntry;
import iskallia.vault.init.ModConfigs;
import iskallia.vault.init.ModItems;
import iskallia.vault.item.BasicMobEggItem;
import iskallia.vault.item.RandomTierMobEggItem;
import iskallia.vault.util.data.WeightedList;
import jeresources.api.drop.LootDrop;
import jeresources.config.Settings;
import jeresources.entry.MobEntry;
import jeresources.jei.BlankJEIRecipeCategory;
import jeresources.jei.mob.MobWrapper;
import jeresources.reference.Resources;
import jeresources.registry.MobRegistry;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusFactory;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.api.runtime.IRecipesGui;
import net.minecraft.ChatFormatting;
import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.tags.ITag;
import net.minecraftforge.registries.tags.ITagManager;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import javax.annotation.ParametersAreNonnullByDefault;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;

final class JERIntegration {

    private static final RecipeType<MobWrapper> EGG_MOB_DROPS =
            RecipeType.create(JustEnoughVH.ID, "egg_mob_drops", MobWrapper.class);

    private static final RecipeType<EggMobLootPoolPage> EGG_POOL_MOB_LOOT =
            RecipeType.create(JustEnoughVH.ID, "egg_pool_mob_loot", EggMobLootPoolPage.class);

    private static final List<RenderedPoolPanel> RENDERED_POOL_PANELS = new ArrayList<>();
    @Nullable
    private static Screen renderedScreen;
    private static boolean suppressNextLeftRelease;

    @Nullable
    private static final Field RANDOM_TIER_TYPES_FIELD = findRandomTierTypesField();

    private JERIntegration() {
    }

    private record EggMobLootPoolPage(
            ItemStack eggStack,
            List<EggMobLootSummaryHelper.AggregatedDrop<ItemStack, ItemStack>> drops,
            Component label,
            Component line2,
            boolean emptyPlaceholder
    ) {
    }

    private record RenderedPoolPanel(double originX, double originY, EggMobLootPoolPage recipe) {
    }

    @Nullable
    private static Field findRandomTierTypesField() {
        try {
            Field field = RandomTierMobEggItem.class.getDeclaredField("types");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException | SecurityException | LinkageError e) {
            return null;
        }
    }

    static void registerEggMobDropCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModItems.MYSTERY_EGG), EGG_POOL_MOB_LOOT);
        registration.addRecipeCatalyst(new ItemStack(ModItems.MYSTERY_HOSTILE_EGG), EGG_POOL_MOB_LOOT);
        registration.addRecipeCatalyst(new ItemStack(ModItems.VAULT_HOSTILE_EGG), EGG_POOL_MOB_LOOT);
    }

    static void registerEggMobDropCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new EggMobCategory(guiHelper));
        registration.addRecipeCategories(new EggMobLootPoolCategory(guiHelper));
    }

    static void registerEggMobDrops(IRecipeRegistration registration) {
        Map<EntityType<?>, List<MobEntry>> mobEntries = getJERMobEntriesByType();
        if (mobEntries.isEmpty()) {
            JustEnoughVH.LOGGER.debug("JER MobRegistry returned 0 mob entries for {}", EGG_MOB_DROPS.getUid());
            return;
        }

        List<MobWrapper> recipes = new ArrayList<>();
        Map<ResourceLocation, Set<MobEntry>> seenByEggItem = new HashMap<>();

        for (Item item : ForgeRegistries.ITEMS.getValues()) {
            if (!(item instanceof BasicMobEggItem eggItem)) {
                continue;
            }
            try {
                ItemStack eggStack = new ItemStack(item);
                ResourceLocation itemKey = item.getRegistryName();
                if (itemKey == null) {
                    continue;
                }
                Set<MobEntry> seenEntries = seenByEggItem.computeIfAbsent(
                        itemKey, k -> Collections.newSetFromMap(new IdentityHashMap<>()));
                boolean isRandomTier = item instanceof RandomTierMobEggItem;
                for (EntityType<?> entityType : getEntityTypesForEgg(eggItem, null)) {
                    if (entityType == null) {
                        continue;
                    }
                    List<MobEntry> matchingEntries = mobEntries.get(entityType);
                    if (matchingEntries == null || matchingEntries.isEmpty()) {
                        continue;
                    }
                    for (MobEntry mobEntry : matchingEntries) {
                        if (mobEntry == null || !seenEntries.add(mobEntry)) {
                            continue;
                        }
                        if (!isRandomTier && isAlreadyLinkedInNativeJer(mobEntry, item)) {
                            continue;
                        }
                        recipes.add(new EggMobWrapper(mobEntry, eggStack));
                    }
                }
            } catch (RuntimeException | LinkageError e) {
                JustEnoughVH.LOGGER.debug("Skipping Vault mob egg {} during JER recipe registration", item.getRegistryName(), e);
            }
        }

        if (!recipes.isEmpty()) {
            registration.addRecipes(EGG_MOB_DROPS, recipes);
        } else {
            JustEnoughVH.LOGGER.debug("JEI recipe provider for {} returned 0 recipes", EGG_MOB_DROPS.getUid());
        }

        List<EggMobLootPoolPage> poolPages = buildEggPoolMobLootPages(mobEntries);
        if (!poolPages.isEmpty()) {
            registration.addRecipes(EGG_POOL_MOB_LOOT, poolPages);
        } else {
            JustEnoughVH.LOGGER.debug("JEI recipe provider for {} returned 0 recipes", EGG_POOL_MOB_LOOT.getUid());
        }
    }

    private static List<EggMobLootPoolPage> buildEggPoolMobLootPages(Map<EntityType<?>, List<MobEntry>> mobEntries) {
        List<EggMobLootPoolPage> pages = new ArrayList<>();
        pages.addAll(buildGroupPages(
                new ItemStack(ModItems.MYSTERY_EGG),
                ModConfigs.MYSTERY_EGG != null ? ModConfigs.MYSTERY_EGG.POOL : null,
                "Passive Mob Drops",
                mobEntries));
        pages.addAll(buildGroupPages(
                new ItemStack(ModItems.MYSTERY_HOSTILE_EGG),
                ModConfigs.MYSTERY_HOSTILE_EGG != null ? ModConfigs.MYSTERY_HOSTILE_EGG.POOL : null,
                "Hostile Mob Drops",
                mobEntries));
        pages.addAll(buildGroupPages(
                new ItemStack(ModItems.VAULT_HOSTILE_EGG),
                ModConfigs.VAULT_HOSTILE_EGG != null ? ModConfigs.VAULT_HOSTILE_EGG.POOL : null,
                "Vault Mob Drops",
                mobEntries));
        return pages;
    }

    private static List<EggMobLootPoolPage> buildGroupPages(
            ItemStack poolEgg,
            @Nullable WeightedList<ProductEntry> pool,
            String groupLabel,
            Map<EntityType<?>, List<MobEntry>> mobEntries
    ) {
        List<EggMobLootSummaryHelper.SourceDrop<ItemStack, ItemStack>> sources = new ArrayList<>();
        if (pool != null && !pool.isEmpty()) {
            pool.forEach(entry -> collectPoolEntryDrops(entry, mobEntries, sources));
        }

        List<EggMobLootSummaryHelper.AggregatedDrop<ItemStack, ItemStack>> aggregated =
                EggMobLootSummaryHelper.aggregateDrops(sources);
        Component line2 = new TextComponent("Click item to see dropping eggs").withStyle(ChatFormatting.DARK_GRAY);

        if (aggregated.isEmpty()) {
            return List.of(new EggMobLootPoolPage(
                    poolEgg.copy(),
                    List.of(),
                    new TextComponent(groupLabel),
                    line2,
                    true));
        }

        List<List<EggMobLootSummaryHelper.AggregatedDrop<ItemStack, ItemStack>>> chunks =
                EggMobLootSummaryHelper.paginateDrops(aggregated);
        int pageCount = chunks.size();
        List<EggMobLootPoolPage> result = new ArrayList<>(pageCount);
        for (int i = 0; i < pageCount; i++) {
            String pageTitle = EggMobLootSummaryHelper.formatPageLabel(groupLabel, i, pageCount);
            result.add(new EggMobLootPoolPage(
                    poolEgg.copy(),
                    chunks.get(i),
                    new TextComponent(pageTitle),
                    line2,
                    false));
        }
        return result;
    }

    private static void collectPoolEntryDrops(
            @Nullable WeightedList.Entry<ProductEntry> poolEntry,
            Map<EntityType<?>, List<MobEntry>> mobEntries,
            List<EggMobLootSummaryHelper.SourceDrop<ItemStack, ItemStack>> out
    ) {
        if (poolEntry == null || poolEntry.value == null) {
            return;
        }
        try {
            List<ItemStack> eggStacks = resolvePoolEggStacks(poolEntry.value);
            for (ItemStack rawEgg : eggStacks) {
                if (rawEgg == null || rawEgg.isEmpty()) {
                    continue;
                }
                ItemStack cleanEgg = EggLootClickHelper.cleanFocusStack(rawEgg);
                if (!(cleanEgg.getItem() instanceof SpawnEggItem eggItem)) {
                    continue;
                }
                ResourceLocation eggItemId = eggItem.getRegistryName();
                if (eggItemId == null) {
                    continue;
                }
                String eggKey = EggMobLootSummaryHelper.buildStackKey(
                        eggItemId.toString(),
                        EggMobLootSummaryHelper.stripDisplayTag(cleanEgg.getTag()));
                String eggName = cleanEgg.getHoverName().getString();

                for (EntityType<?> entityType : getEntityTypesForEgg(eggItem, cleanEgg.getTag())) {
                    if (entityType == null) {
                        continue;
                    }
                    List<MobEntry> matchingEntries = mobEntries.get(entityType);
                    if (matchingEntries == null || matchingEntries.isEmpty()) {
                        continue;
                    }
                    for (MobEntry mobEntry : matchingEntries) {
                        collectMobEntryDrops(mobEntry, eggKey, eggName, cleanEgg, out);
                    }
                }
            }
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Skipping malformed egg pool entry during JER mob loot aggregation", e);
        }
    }

    private static List<ItemStack> resolvePoolEggStacks(ProductEntry entry) {
        boolean usesTag = entry.tag != null && !entry.tag.isEmpty();
        if (usesTag) {
            ResourceLocation tagId = ResourceLocation.tryParse(entry.tag);
            if (tagId != null) {
                ITagManager<Item> tagManager = ForgeRegistries.ITEMS.tags();
                if (tagManager != null) {
                    ITag<Item> tag = tagManager.getTag(TagKey.create(ForgeRegistries.ITEMS.getRegistryKey(), tagId));
                    List<ItemStack> tagged = new ArrayList<>();
                    for (Item item : tag) {
                        if (item != null && item != Items.AIR) {
                            tagged.add(new ItemStack(item));
                        }
                    }
                    if (!tagged.isEmpty()) {
                        return tagged;
                    }
                }
            }
            ItemStack fallback = entry.generateItemStack();
            return fallback != null && !fallback.isEmpty() ? List.of(fallback) : List.of();
        }

        if (entry.id == null || entry.id.isEmpty()) {
            return List.of();
        }
        Item item = entry.getItem();
        if (item == null) {
            return List.of();
        }
        ResourceLocation itemKey = item.getRegistryName();
        if (itemKey == null || !ForgeRegistries.ITEMS.containsKey(itemKey)) {
            return List.of();
        }
        ItemStack generated = entry.generateItemStack();
        return generated != null && !generated.isEmpty() ? List.of(generated) : List.of();
    }

    private static void collectMobEntryDrops(
            @Nullable MobEntry mobEntry,
            String eggKey,
            String eggName,
            ItemStack cleanEgg,
            List<EggMobLootSummaryHelper.SourceDrop<ItemStack, ItemStack>> out
    ) {
        if (mobEntry == null) {
            return;
        }
        try {
            List<LootDrop> drops = mobEntry.getDrops();
            if (drops == null || drops.isEmpty()) {
                return;
            }
            for (LootDrop drop : drops) {
                if (drop == null) {
                    continue;
                }
                addDropStack(drop.item, eggKey, eggName, cleanEgg, out);
                if (drop.canBeCooked()) {
                    addDropStack(drop.smeltedItem, eggKey, eggName, cleanEgg, out);
                }
            }
        } catch (RuntimeException | LinkageError e) {
            JustEnoughVH.LOGGER.debug("Skipping JER mob entry drops during egg pool aggregation", e);
        }
    }

    private static void addDropStack(
            @Nullable ItemStack rawDrop,
            String eggKey,
            String eggName,
            ItemStack cleanEgg,
            List<EggMobLootSummaryHelper.SourceDrop<ItemStack, ItemStack>> out
    ) {
        if (rawDrop == null || rawDrop.isEmpty()) {
            return;
        }
        ItemStack cleanedDrop = EggMobLootSummaryHelper.cleanDropStack(rawDrop);
        ResourceLocation itemId = cleanedDrop.getItem().getRegistryName();
        if (itemId == null) {
            return;
        }
        String dropKey = EggMobLootSummaryHelper.buildStackKey(itemId.toString(), cleanedDrop.getTag());
        String sortName = cleanedDrop.getHoverName().getString();
        out.add(new EggMobLootSummaryHelper.SourceDrop<>(
                dropKey,
                sortName,
                cleanedDrop,
                eggKey,
                eggName,
                cleanEgg.copy()));
    }

    private static Map<EntityType<?>, List<MobEntry>> getJERMobEntriesByType() {
        Map<EntityType<?>, List<MobEntry>> entries = new HashMap<>();
        MobRegistry registry = MobRegistry.getInstance();
        if (registry == null || registry.getMobs() == null) {
            return entries;
        }
        for (MobEntry mobEntry : registry.getMobs()) {
            if (mobEntry == null) {
                continue;
            }
            try {
                LivingEntity entity = mobEntry.getEntity();
                if (entity != null) {
                    entries.computeIfAbsent(entity.getType(), k -> new ArrayList<>()).add(mobEntry);
                }
            } catch (RuntimeException | LinkageError e) {
                JustEnoughVH.LOGGER.debug("Skipping JER mob entry that failed to create its entity", e);
            }
        }
        return entries;
    }

    private static boolean isAlreadyLinkedInNativeJer(MobEntry mobEntry, Item eggItem) {
        try {
            LivingEntity entity = mobEntry.getEntity();
            if (entity == null) {
                return false;
            }
            ItemStack pickResult = entity.getPickResult();
            return pickResult != null && !pickResult.isEmpty() && pickResult.is(eggItem);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private static List<EntityType<?>> getEntityTypesForEgg(SpawnEggItem eggItem, @Nullable CompoundTag tag) {
        if (eggItem instanceof RandomTierMobEggItem && RANDOM_TIER_TYPES_FIELD != null) {
            try {
                Object value = RANDOM_TIER_TYPES_FIELD.get(eggItem);
                if (value instanceof List<?> suppliers) {
                    List<EntityType<?>> entityTypes = new ArrayList<>(suppliers.size());
                    for (Object supplier : suppliers) {
                        if (supplier instanceof Supplier<?> typedSupplier
                                && typedSupplier.get() instanceof EntityType<?> entityType) {
                            entityTypes.add(entityType);
                        }
                    }
                    if (!entityTypes.isEmpty()) {
                        return entityTypes;
                    }
                }
            } catch (IllegalAccessException | RuntimeException ignored) {
            }
        }
        EntityType<?> fallback = eggItem.getType(tag);
        return fallback != null ? List.of(fallback) : List.of();
    }

    static void beginEggMobLootScreenRender(@Nullable Screen screen) {
        RENDERED_POOL_PANELS.clear();
        renderedScreen = screen;
    }

    static void onEggMobLootScreenOpen() {
        RENDERED_POOL_PANELS.clear();
        renderedScreen = null;
        suppressNextLeftRelease = false;
    }

    static boolean handleEggMobLootMouseClicked(Screen screen, double mouseX, double mouseY, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        if (Screen.hasShiftDown() || Screen.hasControlDown() || Screen.hasAltDown()) {
            return false;
        }
        IJeiRuntime runtime = TheVaultJEIPlugin.getJeiRuntime();
        if (runtime == null || screen != runtime.getRecipesGui() || screen != renderedScreen || RENDERED_POOL_PANELS.isEmpty()) {
            return false;
        }

        List<EggLootClickHelper.PanelBounds> bounds = new ArrayList<>(RENDERED_POOL_PANELS.size());
        for (RenderedPoolPanel panel : RENDERED_POOL_PANELS) {
            bounds.add(new EggLootClickHelper.PanelBounds(panel.originX(), panel.originY()));
        }
        Optional<EggLootClickHelper.PanelSlotHit> hitOpt = EggLootClickHelper.findPanelSlotHit(bounds, mouseX, mouseY);
        if (hitOpt.isEmpty()) {
            return false;
        }

        EggLootClickHelper.PanelSlotHit hit = hitOpt.get();
        RenderedPoolPanel panel = RENDERED_POOL_PANELS.get(hit.panelIndex());
        EggMobLootPoolPage recipe = panel.recipe();
        if (recipe.emptyPlaceholder() || hit.slotIndex() >= recipe.drops().size()) {
            return false;
        }

        List<ItemStack> droppingEggs = recipe.drops().get(hit.slotIndex()).droppingEggs();
        List<EggMobLootSummaryHelper.FocusSpec<ItemStack>> specs =
                EggMobLootSummaryHelper.buildUsesFocusSpecs(droppingEggs);
        if (specs.isEmpty()) {
            return false;
        }

        IFocusFactory focusFactory = runtime.getJeiHelpers().getFocusFactory();
        List<IFocus<?>> focuses = new ArrayList<>(specs.size());
        for (EggMobLootSummaryHelper.FocusSpec<ItemStack> spec : specs) {
            ItemStack egg = spec.egg();
            if (egg != null && !egg.isEmpty()) {
                focuses.add(focusFactory.createFocus(spec.role(), VanillaTypes.ITEM_STACK, egg.copy()));
            }
        }
        if (focuses.isEmpty()) {
            return false;
        }

        RENDERED_POOL_PANELS.clear();
        runtime.getRecipesGui().show(focuses);
        suppressNextLeftRelease = true;
        return true;
    }

    static boolean handleEggMobLootMouseReleased(int button) {
        if (suppressNextLeftRelease && button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            suppressNextLeftRelease = false;
            return true;
        }
        return false;
    }

    static final class EggMobWrapper extends MobWrapper {
        private final ItemStack eggStack;

        private EggMobWrapper(MobEntry mob, ItemStack eggStack) {
            super(mob);
            this.eggStack = eggStack.copy();
        }

        @Override
        public boolean hasSpawnEgg() {
            return true;
        }

        @Override
        public ItemStack getSpawnEgg() {
            return eggStack.copy();
        }
    }

    @MethodsReturnNonnullByDefault
    @ParametersAreNonnullByDefault
    private static final class EggMobCategory extends BlankJEIRecipeCategory<MobWrapper> {

        private static final int X_FIRST_ITEM = 97;
        private static final int Y_FIRST_ITEM = 43;

        private EggMobCategory(IGuiHelper guiHelper) {
            super(guiHelper.createDrawable(Resources.Gui.Jei.TABS, 16, 16, 16, 16));
        }

        @Override
        public Component getTitle() {
            return new TextComponent("Vault Egg Mob Drops");
        }

        @Override
        public IDrawable getBackground() {
            return Resources.Gui.Jei.MOB;
        }

        @Override
        public RecipeType<MobWrapper> getRecipeType() {
            return EGG_MOB_DROPS;
        }

        @SuppressWarnings("removal")
        public ResourceLocation getUid() {
            return EGG_MOB_DROPS.getUid();
        }

        @SuppressWarnings("removal")
        public Class<? extends MobWrapper> getRecipeClass() {
            return EGG_MOB_DROPS.getRecipeClass();
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, MobWrapper recipe, IFocusGroup focuses) {
            List<LootDrop> drops = recipe.getDrops();
            int itemsPerRow = Math.max(1, Settings.ITEMS_PER_ROW);
            int itemsPerColumn = Math.max(1, Settings.ITEMS_PER_COLUMN);
            int maxDrops = Math.min(drops.size(), itemsPerRow * itemsPerColumn);

            int xOffset = 0;
            for (int col = 0; col < itemsPerRow; col++) {
                int yOffset = 0;
                for (int row = 0; row < itemsPerColumn; row++) {
                    int index = col + row * itemsPerRow;
                    IRecipeSlotBuilder slot = builder.addSlot(
                                    RecipeIngredientRole.OUTPUT,
                                    X_FIRST_ITEM + xOffset,
                                    Y_FIRST_ITEM + yOffset)
                            .setSlotName(String.valueOf(index))
                            .addTooltipCallback(recipe);
                    if (index < maxDrops) {
                        slot.addItemStacks(drops.get(index).getDrops());
                    }
                    yOffset += 80 / itemsPerColumn;
                }
                xOffset += 72 / itemsPerRow;
            }

            if (recipe.hasSpawnEgg()) {
                ItemStack spawnEgg = recipe.getSpawnEgg();
                if (spawnEgg != null && !spawnEgg.isEmpty()) {
                    builder.addSlot(RecipeIngredientRole.CATALYST, 151, 22).addItemStack(spawnEgg);
                }
            }
        }
    }

    @MethodsReturnNonnullByDefault
    @ParametersAreNonnullByDefault
    private static final class EggMobLootPoolCategory implements IRecipeCategory<EggMobLootPoolPage> {

        private static final ResourceLocation TEXTURE = VaultMod.id("textures/gui/jei/loot_info.png");

        private final IDrawable background;
        private final IDrawable icon;
        private final Component title;

        private EggMobLootPoolCategory(IGuiHelper guiHelper) {
            this.background = guiHelper.createDrawable(TEXTURE, 0, 0, 162, 108);
            this.icon = guiHelper.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(ModItems.VAULT_HOSTILE_EGG));
            this.title = new TextComponent("Egg Mob Loot Pools");
        }

        @Override
        public Component getTitle() {
            return title;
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
        public RecipeType<EggMobLootPoolPage> getRecipeType() {
            return EGG_POOL_MOB_LOOT;
        }

        @SuppressWarnings("removal")
        public ResourceLocation getUid() {
            return EGG_POOL_MOB_LOOT.getUid();
        }

        @SuppressWarnings("removal")
        public Class<? extends EggMobLootPoolPage> getRecipeClass() {
            return EGG_POOL_MOB_LOOT.getRecipeClass();
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, EggMobLootPoolPage recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStack(recipe.eggStack().copy());

            if (recipe.emptyPlaceholder()) {
                ItemStack barrier = new ItemStack(Items.BARRIER);
                barrier.setHoverName(new TextComponent("No configured mob drops found"));
                builder.addSlot(RecipeIngredientRole.RENDER_ONLY, EggLootClickHelper.DROP_GRID_X, EggLootClickHelper.DROP_GRID_Y)
                        .addItemStack(barrier);
                return;
            }

            List<EggMobLootSummaryHelper.AggregatedDrop<ItemStack, ItemStack>> drops = recipe.drops();
            int visible = Math.min(drops.size(), EggLootInfo.MAX_DROP_SLOTS);
            for (int slot = 0; slot < visible; slot++) {
                EggMobLootSummaryHelper.AggregatedDrop<ItemStack, ItemStack> entry = drops.get(slot);
                int x = EggLootClickHelper.DROP_GRID_X + EggLootClickHelper.SLOT_STRIDE * (slot % EggLootClickHelper.DROP_COLUMNS);
                int y = EggLootClickHelper.DROP_GRID_Y + EggLootClickHelper.SLOT_STRIDE * (slot / EggLootClickHelper.DROP_COLUMNS);
                String droppedByLine = EggMobLootSummaryHelper.formatDroppedByLine(entry.droppingEggNames());

                IRecipeSlotBuilder slotBuilder = builder.addSlot(RecipeIngredientRole.OUTPUT, x, y)
                        .setSlotName(EggLootClickHelper.dropSlotName(slot))
                        .addItemStack(entry.drop().copy());

                slotBuilder.addTooltipCallback((slotView, tooltip) -> {
                    if (!droppedByLine.isEmpty()) {
                        tooltip.add(new TextComponent(droppedByLine).withStyle(ChatFormatting.AQUA));
                    }
                    tooltip.add(new TextComponent("Left-click to view dropping egg(s)").withStyle(ChatFormatting.DARK_GRAY));
                });
            }
        }

        @Override
        public void draw(EggMobLootPoolPage recipe, IRecipeSlotsView recipeSlotsView, PoseStack stack, double mouseX, double mouseY) {
            IRecipeCategory.super.draw(recipe, recipeSlotsView, stack, mouseX, mouseY);
            if (renderedScreen instanceof IRecipesGui) {
                Vector4f origin = new Vector4f(0.0F, 0.0F, 0.0F, 1.0F);
                origin.transform(stack.last().pose());
                RENDERED_POOL_PANELS.add(new RenderedPoolPanel(origin.x(), origin.y(), recipe));
            }
            Minecraft minecraft = Minecraft.getInstance();
            int xPos = 0;
            int yPos = -(minecraft.font.lineHeight + 4);
            minecraft.font.draw(stack, recipe.line2(), xPos, yPos, 0xFF000000);
            yPos -= minecraft.font.lineHeight + 2;
            minecraft.font.draw(stack, recipe.label(), xPos, yPos, 0xFF000000);
        }
    }
}

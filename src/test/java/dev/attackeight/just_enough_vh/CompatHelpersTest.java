package dev.attackeight.just_enough_vh;

import dev.attackeight.just_enough_vh.mixin.JustEnoughVHMixinPlugin;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class CompatHelpersTest {

    @Test
    void recordMinLevelAlwaysStoresTrueMinimumRegardlessOfOrder() {
        Map<ResourceLocation, Integer> map = new HashMap<>();
        ResourceLocation itemA = ResourceLocation.fromNamespaceAndPath("the_vault", "vault_diamond");
        ResourceLocation itemB = ResourceLocation.fromNamespaceAndPath("the_vault", "pog");

        JustEnoughVH.recordMinLevel(map, itemA, 50);
        JustEnoughVH.recordMinLevel(map, itemA, 10);
        JustEnoughVH.recordMinLevel(map, itemA, 30);
        JustEnoughVH.recordMinLevel(map, itemB, 0);
        JustEnoughVH.recordMinLevel(map, itemB, 25);
        JustEnoughVH.recordMinLevel(map, null, 5);

        assertEquals(2, map.size());
        assertEquals(10, map.get(itemA));
        assertEquals(0, map.get(itemB));
    }

    @Test
    void sessionBooleanLatchReturnsFalseBeforeLoadWithoutLatching() {
        JustEnoughVH.SessionBooleanLatch latch = new JustEnoughVH.SessionBooleanLatch();
        AtomicBoolean loaded = new AtomicBoolean(false);
        AtomicBoolean value = new AtomicBoolean(true);

        // Before config loads, returns false and does NOT permanently latch false.
        assertFalse(latch.get(loaded::get, value::get));
        loaded.set(true);
        // Once loaded, latches the real value (true).
        assertTrue(latch.get(loaded::get, value::get));
        // Live config flip to false is ignored until restart.
        value.set(false);
        assertTrue(latch.get(loaded::get, value::get));
    }

    @Test
    void sessionBooleanLatchLatchesFalseAcrossLiveReloadFlipToTrue() {
        JustEnoughVH.SessionBooleanLatch latch = new JustEnoughVH.SessionBooleanLatch();
        AtomicBoolean value = new AtomicBoolean(false);

        assertFalse(latch.get(() -> true, value::get));
        // Simulates player toggling enable_hidden from false to true mid-session:
        // latched value stays false until restart.
        value.set(true);
        assertFalse(latch.get(() -> true, value::get));
    }

    @Test
    void sessionBooleanLatchHandlesIllegalStateExceptionGracefully() {
        JustEnoughVH.SessionBooleanLatch latch = new JustEnoughVH.SessionBooleanLatch();
        assertFalse(latch.get(() -> true, () -> {
            throw new IllegalStateException("Config not ready");
        }));
        // Exception must not permanently latch false.
        assertTrue(latch.get(() -> true, () -> true));
    }

    @Test
    void modConfigShouldShowSafelyReturnsFalseBeforeConfigLoads() {
        assertFalse(JustEnoughVH.ModConfig.shouldShow());
    }

    @Test
    void mixinPluginGatesLevelFollowingMixinOnTargetClassPresence() {
        String mixinName = "dev.attackeight.just_enough_vh.mixin.LevelFollowingRecipePagesMixin";
        String targetRes = "iskallia/vault/integration/jei/LevelFollowingRecipePages.class";

        assertTrue(JustEnoughVHMixinPlugin.shouldApplyMixin(mixinName, targetRes::equals));
        assertFalse(JustEnoughVHMixinPlugin.shouldApplyMixin(mixinName, res -> false));
        assertTrue(JustEnoughVHMixinPlugin.shouldApplyMixin(
                "dev.attackeight.just_enough_vh.mixin.IntegrationJEIMixin", res -> false));
        assertTrue(JustEnoughVHMixinPlugin.shouldApplyMixin(
                "dev.attackeight.just_enough_vh.mixin.accessors.BountyBoardRewardsConfigAccessor", res -> false));
        assertTrue(JustEnoughVHMixinPlugin.shouldApplyMixin(
                "dev.attackeight.just_enough_vh.mixin.accessors.BountyEntryAccessor", res -> false));
    }
}

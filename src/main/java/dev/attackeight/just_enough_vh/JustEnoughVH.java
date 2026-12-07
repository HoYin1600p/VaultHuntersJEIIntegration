package dev.attackeight.just_enough_vh;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;

@Mod(JustEnoughVH.ID)
public class JustEnoughVH {

    public static final String ID = "just_enough_vh";

    public static final Logger LOGGER = LogUtils.getLogger();

    public JustEnoughVH() {
        ModLoadingContext.get().registerConfig(Type.CLIENT, ModConfig.SPEC, ID + "-client.toml");
    }

    public static final Map<ResourceLocation, Integer> BLACK_MARKET_ITEMS = new ConcurrentHashMap<>();
    public static final Map<ResourceLocation, Integer> OMEGA_BLACK_MARKET_ITEMS = new ConcurrentHashMap<>();
    public static final Map<ResourceLocation, Integer> SHOP_PEDESTAL_ITEMS = new ConcurrentHashMap<>();

    public static void recordMinLevel(Map<ResourceLocation, Integer> map, @Nullable ResourceLocation itemId, int level) {
        if (itemId != null) {
            map.merge(itemId, level, Math::min);
        }
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(JustEnoughVH.ID, path);
    }

    public static boolean vaLoaded() {
        return ModList.get().isLoaded("vaultadditions");
    }

    /**
     * Latches a boolean config value once loaded so callers observe a consistent setting
     * across JEI reloads until the game restarts.
     */
    static final class SessionBooleanLatch {
        @Nullable
        private volatile Boolean latched;

        boolean get(BooleanSupplier isLoaded, BooleanSupplier reader) {
            Boolean cached = latched;
            if (cached != null) {
                return cached;
            }
            try {
                if (!isLoaded.getAsBoolean()) {
                    return false;
                }
                boolean value = reader.getAsBoolean();
                latched = value;
                return value;
            } catch (IllegalStateException e) {
                return false;
            }
        }
    }

    public static class ModConfig {
        public static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
        public static final ForgeConfigSpec SPEC;

        private static final ForgeConfigSpec.BooleanValue SHOW;
        private static final SessionBooleanLatch SHOW_LATCH = new SessionBooleanLatch();

        public static boolean shouldShow() {
            return SHOW_LATCH.get(SPEC::isLoaded, SHOW::get);
        }

        static {
            SHOW = BUILDER.comment("Should JEI show loot tables for items not used in the base mod pack. Requires a game restart.")
                    .define("enable_hidden", false);
            SPEC = BUILDER.build();
        }
    }
}

package dev.attackeight.just_enough_vh.mixin.accessors;

import iskallia.vault.config.bounty.BountyBoardRewardsConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = BountyBoardRewardsConfig.Entry.class, remap = false)
public interface BountyEntryAccessor {

    @Accessor("minLevel")
    int justEnoughVh$getMinLevel();

    @Accessor("maxLevel")
    int justEnoughVh$getMaxLevel();

    @Accessor("minGreedTier")
    int justEnoughVh$getMinGreedTier();
}

package dev.attackeight.just_enough_vh.mixin.accessors;

import iskallia.vault.config.bounty.BountyBoardRewardsConfig;
import iskallia.vault.gear.VaultGearRarity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Map;

@Mixin(value = BountyBoardRewardsConfig.class, remap = false)
public interface BountyBoardRewardsConfigAccessor {

    @Accessor("rewardsByRarity")
    Map<VaultGearRarity, List<BountyBoardRewardsConfig.Entry>> justEnoughVh$getRewardsByRarity();
}

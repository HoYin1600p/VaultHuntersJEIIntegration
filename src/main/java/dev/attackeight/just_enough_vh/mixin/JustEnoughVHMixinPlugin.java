package dev.attackeight.just_enough_vh.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public class JustEnoughVHMixinPlugin implements IMixinConfigPlugin {

    static final String LEVEL_FOLLOWING_MIXIN = "dev.attackeight.just_enough_vh.mixin.LevelFollowingRecipePagesMixin";
    static final String LEVEL_FOLLOWING_TARGET_RESOURCE = "iskallia/vault/integration/jei/LevelFollowingRecipePages.class";

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        return shouldApplyMixin(mixinClassName,
                resource -> JustEnoughVHMixinPlugin.class.getClassLoader().getResource(resource) != null);
    }

    public static boolean shouldApplyMixin(String mixinClassName, Predicate<String> resourceExists) {
        if (LEVEL_FOLLOWING_MIXIN.equals(mixinClassName)) {
            return resourceExists.test(LEVEL_FOLLOWING_TARGET_RESOURCE);
        }
        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}

package org.confluence.better_experience.mixin;

import net.neoforged.fml.loading.LoadingModList;
import org.confluence.better_experience.intergration.OptionalMod;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class IntegrationMixinPlugin implements IMixinConfigPlugin {
    private boolean confluenceLoaded;
    private boolean jeiLoaded;

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList mods = LoadingModList.get();
        confluenceLoaded = OptionalMod.CONFLUENCE.isDiscovered(mods);
        jeiLoaded = OptionalMod.JEI.isDiscovered(mods);
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".JeiRecipeTransferManagerMixin")) {
            return confluenceLoaded && jeiLoaded;
        }
        if (mixinClassName.contains(".mixin.integration.confluence.")) {
            return confluenceLoaded;
        }
        return true;
    }

    @Override
    public String getRefMapperConfig() {
        return null;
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

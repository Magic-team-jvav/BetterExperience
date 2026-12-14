package com.github.edg_thexu.better_experience.mixin;

import net.minecraftforge.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class IntegrationMixinPlugin implements IMixinConfigPlugin {
    private final Set<String> loaded = new java.util.HashSet<>();

    @Override
    public void onLoad(String mixinPackage) {
        LoadingModList.get().getMods().forEach(mod -> loaded.add(mod.getModId()));
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        if (mixin.endsWith(".JeiRecipeTransferManagerMixin"))
            return loaded.contains("jei") && loaded.contains("confluence");
        if (mixin.contains(".integration.terra_entity.")) return loaded.contains("terra_entity");
        if (mixin.endsWith(".StackNetworkMixin")) return !loaded.contains("confluence_magic_lib");
        if (mixin.endsWith(".ContainerStackLimitMixin")) return !loaded.contains("confluence");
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

package org.confluence.better_experience.intergration;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.LoadingModList;

public enum OptionalMod {
    CONFLUENCE("confluence"),
    MAGIC_LIB("confluence_magic_lib"),
    TERRA_CURIO("terra_curio"),
    CURIOS("curios"),
    SOPHISTICATED_STORAGE("sophisticatedstorage"),
    JEI("jei");

    private final String id;

    OptionalMod(String id) {
        this.id = id;
    }

    public boolean isLoaded() {
        return ModList.get().isLoaded(id);
    }

    // Mixin 加载早于运行期模组列表初始化，此时使用发现阶段的列表。
    public boolean isDiscovered(LoadingModList mods) {
        return mods.getModFileById(id) != null;
    }
}

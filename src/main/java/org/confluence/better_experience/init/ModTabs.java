package org.confluence.better_experience.init;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.Better_experience;

public final class ModTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Better_experience.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> BETTER_EXPERIENCE = TABS.register("better_experience",
        () -> CreativeModeTab.builder().icon(() -> ModItems.MAGIC_BOOM_STAFF.toStack())
            .title(Component.translatable("creativetab.better_experience.item"))
            .displayItems((parameters, output) -> {
                ModItems.TOOLS.getEntries().forEach(block -> output.accept(block.get()));
                ModItems.ITEMS.getEntries().forEach(block -> output.accept(block.get()));

            }).build()
    );

}

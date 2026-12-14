package com.github.edg_thexu.better_experience.data.gen;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.init.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.generators.ItemModelProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {

    private static final ResourceLocation MISSING_ITEM = Better_experience.space("item/item_icon");
    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, Better_experience.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        ModItems.ITEMS.getEntries().forEach(item -> {
            String path = item.getId().getPath();
            // 两种机器的物品模型在主资源中维护。
            if (path.equals("auto_fish_block") || path.equals("auto_sell_block")) {
                return;
            }
            withExistingParent(path, Better_experience.space("block/" + path));
        });

        ModItems.TOOLS.getEntries().forEach(item -> {
            String path = item.getId().getPath();
            switch (path) {
                case "bottled_ship", "shimmer_ship" -> withExistingParent(path, "minecraft:item/generated")
                    .texture("layer0", path.equals("shimmer_ship") ? "minecraft:item/experience_bottle" : "minecraft:item/glass_bottle")
                    .texture("layer1", "minecraft:item/oak_boat");
                case "ammo_chain", "potion_bag" -> withExistingParent(path, "minecraft:item/generated")
                    .texture("layer0", Better_experience.space("item/" + path));
                default -> withExistingParent(path, "minecraft:item/handheld")
                    .texture("layer0", Better_experience.space("item/" + path));
            }
        });
    }
}

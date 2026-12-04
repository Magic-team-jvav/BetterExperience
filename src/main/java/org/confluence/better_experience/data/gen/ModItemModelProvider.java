package org.confluence.better_experience.data.gen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.init.ModItems;

public class ModItemModelProvider extends ItemModelProvider {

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

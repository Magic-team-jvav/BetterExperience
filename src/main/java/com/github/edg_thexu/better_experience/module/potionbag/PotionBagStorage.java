package com.github.edg_thexu.better_experience.module.potionbag;

import com.github.edg_thexu.better_experience.data.component.ItemContainerComponent;
import com.github.edg_thexu.better_experience.data.component.PotionBagContents;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import net.minecraft.world.item.ItemStack;

public final class PotionBagStorage {
    private PotionBagStorage() {
    }

    public static PotionBagContents read(ItemStack bag) {
        var current = bag.get(ModDataComponentTypes.POTION_BAG_CONTENTS.get());
        if (current != null) return current;
        // 旧袋子按槽保存，第一次写入新格式时才清除旧数据。
        var legacy = ItemContainerComponent.read(bag);
        if (legacy == null) return PotionBagContents.EMPTY;
        var migrated = PotionBagContents.EMPTY.withAutoCollect(legacy.isAutoCollect());
        for (int i = 0; i < legacy.getContainerSize(); i++) {
            var item = legacy.getItem(i);
            if (!item.isEmpty()) migrated = migrated.insert(item, item.getCount());
        }
        return migrated;
    }

    public static void write(ItemStack bag, PotionBagContents contents) {
        bag.set(ModDataComponentTypes.POTION_BAG_CONTENTS.get(), contents);
        bag.remove(ModDataComponentTypes.ITEM_CONTAINER_COMPONENT.get());
        bag.removeTagKey("better_experience:item_container");
    }

    public static int insert(ItemStack bag, ItemStack input, int requested) {
        if (!PotionEffectRules.isPotion(input) || requested <= 0) return 0;
        var previous = read(bag);
        int index = previous.indexOf(input);
        int oldCount = index < 0 ? 0 : previous.entries().get(index).count();
        int accepted = Math.min(Math.min(requested, input.getCount()), Integer.MAX_VALUE - oldCount);
        var updated = previous.insert(input, accepted);
        if (updated == previous) return 0;
        write(bag, updated);
        input.shrink(accepted);
        return accepted;
    }
}

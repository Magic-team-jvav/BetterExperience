package org.confluence.better_experience.utils;

import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ModUtils {
    private ModUtils() {
    }

    // 将兼容物品并入非空堆叠，返回转移数量。
    public static int mergeItemStacks(ItemStack source, ItemStack target) {
        if (source == target || source.isEmpty() || target.isEmpty()
            || !ItemStack.isSameItemSameComponents(source, target)) {
            return 0;
        }
        int transfer = Math.clamp(target.getMaxStackSize() - target.getCount(), 0, source.getCount());
        target.grow(transfer);
        source.shrink(transfer);
        return transfer;
    }

    public static boolean tryAddItemStackToItemStacks(ItemStack item, List<ItemStack> items) {
        for (ItemStack current : items) {
            if (item.isEmpty()) return true;
            mergeItemStacks(item, current);
        }
        return item.isEmpty();
    }

    public static boolean tryPlaceBackItemStackToItemStacks(ItemStack item, List<ItemStack> items) {
        if (tryAddItemStackToItemStacks(item, items)) return true;
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).isEmpty()) {
                int transfer = Math.min(item.getCount(), item.getMaxStackSize());
                items.set(index, item.copyWithCount(transfer));
                item.shrink(transfer);
                if (item.isEmpty()) return true;
            }
        }
        return false;
    }

    public static void unionItemStacks(List<ItemStack> items) {
        for (int index = 0; index < items.size(); index++) {
            ItemStack current = items.get(index);
            if (current.isEmpty()) continue;
            for (int next = index + 1; next < items.size() && current.getCount() < current.getMaxStackSize(); next++) {
                mergeItemStacks(items.get(next), current);
            }
        }
    }
}

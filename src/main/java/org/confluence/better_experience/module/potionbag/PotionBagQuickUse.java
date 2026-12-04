package org.confluence.better_experience.module.potionbag;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.item.PotionBag;
import org.confluence.mod.common.attachment.PlayerVoidVaultContainer;

import java.util.ArrayList;
import java.util.Map;

// 将药水袋中的药剂样本加入原生选择流程，并从实际来源扣除消耗。
public final class PotionBagQuickUse {
    private PotionBagQuickUse() {
    }

    public static Iterable<ItemStack> candidates(Player player, Iterable<ItemStack> carried,
                                                 Map<ItemStack, ItemStack> sources) {
        var items = new ArrayList<ItemStack>();
        carried.forEach(items::add);
        if (player.getOffhandItem().getItem() instanceof PotionBag) items.add(player.getOffhandItem());
        // 遍历快照，避免把新增的样本当作玩家携带的药水袋。
        for (ItemStack bag : new ArrayList<>(items)) {
            if (!(bag.getItem() instanceof PotionBag)) continue;
            for (var entry : PotionBagStorage.read(bag).entries()) {
                if (!entry.enabled()) continue;
                ItemStack sample = entry.item();
                items.add(sample);
                sources.put(sample, bag);
            }
        }
        return items;
    }

    public static void consume(Player player, ItemStack bag, ItemStack sample) {
        if (player.level().isClientSide) return;
        var contents = PotionBagStorage.read(bag);
        int index = contents.indexOf(sample);
        if (index < 0 || !contents.entries().get(index).enabled()) return;
        ItemStack result = sample.copyWithCount(1).finishUsingItem(player.level(), player);
        if (!player.hasInfiniteMaterials()) {
            PotionBagStorage.write(bag, contents.remove(index, 1));
            if (!result.isEmpty() && !player.getInventory().add(result)) player.drop(result, false);
            player.getInventory().setChanged();
            var vault = PlayerVoidVaultContainer.of(player);
            for (ItemStack item : vault.getItems()) {
                if (item == bag) {
                    vault.setChanged();
                    break;
                }
            }
        }
    }
}

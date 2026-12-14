package com.github.edg_thexu.better_experience.module.potionbag;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.item.PotionBag;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.confluence.mod.api.event.item.PotionUseEvent;
import org.confluence.mod.common.attachment.PlayerVoidVaultContainer;
import org.confluence.mod.common.item.potion.HealingPotionItem;
import org.confluence.mod.common.item.potion.ManaPotionItem;
import org.confluence.mod.common.item.storage.VoidBagItem;

public final class PotionBagQuickUse {
    @SubscribeEvent
    public void drink(PotionUseEvent.Drink event) {
        if (!CommonConfig.INSTANTLY_DRINK.get() || event.getUseResult() != null) return;
        Player player = event.getEntity();
        event.setUseResult(InteractionResultHolder.consume(event.getStack().finishUsingItem(player.level(), player)));
    }

    @SubscribeEvent
    public void quickUse(PotionUseEvent.QuickUse event) {
        Player player = event.getEntity();
        addCandidates(event, player.getOffhandItem());
        for (ItemStack bag : VoidBagItem.accessibleItems(player)) addCandidates(event, bag);
    }

    private static void addCandidates(PotionUseEvent.QuickUse event, ItemStack bag) {
        if (!(bag.getItem() instanceof PotionBag)) return;
        for (var entry : PotionBagStorage.read(bag).entries()) {
            if (!entry.enabled()) continue;
            ItemStack sample = entry.item();
            if (!event.getType().isInstance(sample.getItem())) continue;
            int amount;
            if (sample.getItem() instanceof HealingPotionItem healing) amount = healing.getHealAmount();
            else if (sample.getItem() instanceof ManaPotionItem mana) amount = mana.getAmount();
            else continue;
            event.getCandidates().add(new PotionUseEvent.QuickUse.Candidate(sample, amount,
                stack -> consume(event.getEntity(), bag, stack)));
        }
    }

    private static void consume(Player player, ItemStack bag, ItemStack sample) {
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
            for (ItemStack item : vault.items) {
                if (item == bag) {
                    vault.setChanged();
                    break;
                }
            }
        }
    }
}

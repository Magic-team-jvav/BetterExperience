package com.github.edg_thexu.better_experience.intergration.confluence;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.attachment.PlayerPiggyBankContainer;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.util.PlayerUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

public final class ConfluenceCoins {
    private ConfluenceCoins() {
    }

    public static boolean depositSale(Player player, long amount) {
        var extra = ExtraInventory.of(player);
        List<ItemStack> slots = new ArrayList<>(extra.getAllCoins());
        // 先试算钱币栏和存钱罐，整笔收入都能存下时才写回。
        long remaining = merge(slots, amount, ItemStack::getMaxStackSize);
        if (remaining >= amount) {
            slots = extra.getAllCoins();
            remaining = amount;
        }
        if (remaining > 0) {
            var bank = PlayerPiggyBankContainer.of(player);
            var planned = new ArrayList<>(bank.items);
            if (merge(planned, remaining, coin -> Math.min(coin.getMaxStackSize(), bank.getMaxStackSize())) != 0)
                return false;
            commit(bank, planned);
        }
        for (int i = 0; i < slots.size(); i++) {
            if (!ItemStack.matches(extra.getCoins(i), slots.get(i))) extra.setCoins(i, slots.get(i));
        }
        return true;
    }

    public static void depositCarried(Player player, List<ItemStack> coins) {
        if (coins.isEmpty()) return;
        var bank = PlayerPiggyBankContainer.of(player);
        var planned = new ArrayList<>(bank.items);
        boolean changed = false;
        for (ItemStack stack : coins) {
            long unit = value(stack);
            if (unit == 0) continue;
            long amount = unit * stack.getCount();
            var next = new ArrayList<>(planned);
            long rest = merge(next, amount, coin -> Math.min(coin.getMaxStackSize(), bank.getMaxStackSize()));
            // 余款必须能用原面额表示，且不能挤出存钱罐里的原有余额。
            if (rest >= amount || rest % unit != 0) continue;
            stack.shrink((int) ((amount - rest) / unit));
            planned = next;
            changed = true;
        }
        if (changed) {
            commit(bank, planned);
            player.getInventory().setChanged();
        }
    }

    private static void commit(PlayerPiggyBankContainer bank, List<ItemStack> slots) {
        for (int i = 0; i < slots.size(); i++) {
            if (!ItemStack.matches(bank.getItem(i), slots.get(i))) bank.setItemNoUpdate(i, slots.get(i));
        }
        bank.setChanged();
    }

    private static long value(ItemStack stack) {
        return stack.isEmpty() || stack.hasTag() ? 0 : CoinItem.valueOf(stack.getItem());
    }

    // 试算列表和真实库存共享物品栈，只替换列表元素，不能原地修改数量。
    private static long merge(List<ItemStack> slots, long amount, ToIntFunction<ItemStack> stackLimit) {
        for (int i = 0; i < slots.size(); i++) {
            ItemStack stack = slots.get(i);
            long unit = value(stack);
            if (unit == 0) continue;
            amount += unit * stack.getCount();
            slots.set(i, ItemStack.EMPTY);
        }
        int slot = 0;
        for (var entry : PlayerUtils.decodeCoin(amount).platinum2CopperEntries()) {
            int count = entry.getIntValue();
            if (count == 0) continue;
            ItemStack coin = new ItemStack(entry.getKey());
            int limit = stackLimit.applyAsInt(coin);
            while (count > 0) {
                while (slot < slots.size() && !slots.get(slot).isEmpty()) slot++;
                if (slot == slots.size() || limit <= 0) return amount;
                int moved = Math.min(count, limit);
                slots.set(slot++, coin.copyWithCount(moved));
                count -= moved;
                amount -= CoinItem.valueOf(entry.getKey()) * moved;
            }
        }
        return amount;
    }
}

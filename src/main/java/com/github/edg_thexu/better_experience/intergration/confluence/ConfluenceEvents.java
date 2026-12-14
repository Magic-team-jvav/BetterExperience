package com.github.edg_thexu.better_experience.intergration.confluence;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.confluence.lib.common.component.ModRarity;
import org.confluence.mod.common.attachment.PlayerSafeContainer;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.common.menu.PiggyBankMenu;
import org.confluence.mod.common.menu.VoidVaultMenu;

import java.util.ArrayList;
import java.util.Locale;

public final class ConfluenceEvents {
    // PortLib 1.3.4 读取默认组件时返回 Optional，改用 Forge 稀有度保留汇流的名称颜色。
    public static final Rarity ORANGE = rarity(ModRarity.ORANGE);
    public static final Rarity YELLOW = rarity(ModRarity.YELLOW);
    public static final Rarity CYAN = rarity(ModRarity.CYAN);
    public static final Rarity BLUE = rarity(ModRarity.BLUE);

    private static Rarity rarity(ModRarity rarity) {
        return Rarity.create("BETTER_EXPERIENCE_" + rarity.name().toUpperCase(Locale.ROOT), style -> style.withColor(rarity.color()));
    }

    @SubscribeEvent
    public void autoDeposit(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player.tickCount % 60 != 0
            || !CommonConfig.AUTO_SAVE_MONEY.get() || !player.isAlive() || player.isSpectator()) return;
        boolean hasBank = false;
        var coins = new ArrayList<ItemStack>();
        for (var stack : player.getInventory().items) {
            if (stack.is(FunctionalBlocks.PIGGY_BANK.asItem())) hasBank = true;
            else if (stack.getItem() instanceof CoinItem) coins.add(stack);
        }
        if (hasBank) ConfluenceCoins.depositCarried(player, coins);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void openStorage(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        var stack = event.getItemStack();
        var player = event.getEntity();
        if (stack.is(FunctionalBlocks.PIGGY_BANK.asItem())) {
            if (player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inventory, opener) -> {
                    var menu = new PiggyBankMenu(id, inventory);
                    var container = menu.getContainer();
                    container.setActiveContainer(null);
                    container.startOpen(opener);
                    return menu;
                }, Component.translatable("container.confluence.piggy_bank")));
            }
        } else if (stack.is(FunctionalBlocks.SAFE.asItem())) {
            if (player instanceof ServerPlayer server) {
                server.openMenu(new SimpleMenuProvider((id, inventory, opener) -> {
                    var container = PlayerSafeContainer.of(opener);
                    container.setActiveContainer(null);
                    return new ChestMenu(MenuType.GENERIC_9x6, id, inventory, container, 6);
                }, Component.translatable("container.confluence.safe")));
            }
        } else if (stack.is(FunctionalBlocks.VOID_VAULT.asItem())) {
            if (player instanceof ServerPlayer server) {
                VoidVaultMenu.open(server, viewer -> viewer.isAlive() && !viewer.isRemoved()
                    && viewer.getMainHandItem().is(FunctionalBlocks.VOID_VAULT.asItem()));
            }
        } else return;
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

}

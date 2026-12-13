package org.confluence.better_experience.intergration.confluence;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.module.lootpity.LootPity;
import org.confluence.better_experience.module.lootpity.PityRolls;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.mod.api.event.crafting.CookingTimeEvent;
import org.confluence.mod.api.event.growth.HerbBloomEvent;
import org.confluence.mod.api.event.growth.StoneSaplingGrowthEvent;
import org.confluence.mod.api.event.item.BossSummonConsumeEvent;
import org.confluence.mod.api.event.loot.PercentageLootRollEvent;
import org.confluence.mod.common.attachment.PlayerSafeContainer;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.confluence.mod.common.item.common.CoinItem;
import org.confluence.mod.common.menu.PiggyBankMenu;
import org.confluence.mod.common.menu.VoidVaultMenu;

import java.util.ArrayList;

public final class ConfluenceEvents {
    @SubscribeEvent
    public void autoDeposit(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 60 != 0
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

    @SubscribeEvent
    public void bloom(HerbBloomEvent event) {
        if (CommonConfig.HERB_GROWTH_NO_STRICT.get()) event.setCanBloom(true);
    }

    @SubscribeEvent
    public void grow(StoneSaplingGrowthEvent event) {
        boolean allow = switch (event.getCause()) {
            case RANDOM_TICK ->
                CommonConfig.STONE_SAPLING_TREE_NO_STRICT.get() && event.getLevel().isAreaLoaded(event.getPos(), 1);
            case BONEMEAL -> CommonConfig.VALID_BONEMEAL_TARGET.get();
        };
        if (allow) event.setAllowed(true);
    }

    @SubscribeEvent
    public void cook(CookingTimeEvent event) {
        if (WorldOptions.enabled(event.getLevel(), WorldOptions.Feature.INSTANT_SMELTING)) event.setTicks(1);
    }

    @SubscribeEvent
    public void summon(BossSummonConsumeEvent event) {
        if (CommonConfig.NO_CONSUME_SUMMONER.get()) event.setCanceled(true);
    }

    @SubscribeEvent
    public void roll(PercentageLootRollEvent event) {
        var attempt = LootPity.current(event.getContext());
        if (attempt == null) return;
        double[] scores = event.getProbabilities();
        for (int i = 0; i < scores.length; i++) {
            var item = LootPity.target(event.getCandidates().get(i).entry());
            if (item != null && scores[i] > 0) scores[i] = attempt.score(item, scores[i]);
        }
        event.setProbabilities(PityRolls.probabilities(scores, event.isExclusive()));
    }
}

package org.confluence.better_experience.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.menu.WoodenArrowMenu;
import org.confluence.better_experience.module.autopotion.ForbiddenConfig;
import org.confluence.better_experience.module.potionbag.PotionBagEffects;
import org.confluence.better_experience.networks.c2s.PotionApplyPacketC2S;
import org.confluence.better_experience.networks.s2c.ClientBoundConfigPacket;


@EventBusSubscriber(modid = Better_experience.MODID)
public class PlayerEvents {
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void openStorage(PlayerInteractEvent.RightClickItem event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getItemStack().is(Blocks.ENDER_CHEST.asItem()))
            return;
        if (event.getEntity() instanceof ServerPlayer server) {
            server.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> ChestMenu.threeRows(id, inventory, server.getEnderChestInventory()),
                Component.translatable("container.enderchest")));
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void openArrowTable(UseItemOnBlockEvent event) {
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.BLOCK
            || event.getHand() != InteractionHand.MAIN_HAND || event.getPlayer() == null) return;
        var level = event.getLevel();
        var pos = event.getPos();
        var state = level.getBlockState(pos);
        if (!state.is(Blocks.FLETCHING_TABLE) || !WoodenArrowMenu.enabled(level)) return;
        if (event.getPlayer() instanceof ServerPlayer player) {
            player.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> new WoodenArrowMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                Component.translatable(state.getBlock().getDescriptionId())));
        }
        event.cancelWithResult(ItemInteractionResult.sidedSuccess(level.isClientSide));
    }

    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        PotionBagEffects.tick(event.getEntity());
    }

    @SubscribeEvent
    public static void entityJoinLevel(EntityJoinLevelEvent event) {
        // 欢迎语
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.connection.tickCount == 0)
                player.sendSystemMessage(Component.translatable("better_experience.welcome_message"));
            ClientBoundConfigPacket.sync(player);
            PacketDistributor.sendToPlayer(player, new PotionApplyPacketC2S(player.getData(ModAttachments.AUTO_POTION)));

        }
    }

    @SubscribeEvent
    public static void playerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ForbiddenConfig.sync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void playerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ClientBoundConfigPacket.sync(player);
            if (CommonConfig.FILL_LIFE_ON_RESPAWN.get())
                player.setHealth(player.getMaxHealth());
        }
    }

}

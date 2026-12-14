package com.github.edg_thexu.better_experience.event;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.menu.WoodenArrowMenu;
import com.github.edg_thexu.better_experience.module.autopotion.ForbiddenConfig;
import com.github.edg_thexu.better_experience.module.potionbag.PotionBagEffects;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.networks.c2s.PotionApplyPacketC2S;
import com.github.edg_thexu.better_experience.networks.s2c.ClientBoundConfigPacket;
import com.github.edg_thexu.better_experience.utils.ModUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Better_experience.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class PlayerEvents {
    @SubscribeEvent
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
    public static void openArrowTable(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getEntity().isShiftKeyDown()
            || event.getUseBlock() == net.minecraftforge.eventbus.api.Event.Result.DENY
            || !level.getBlockState(pos).is(Blocks.FLETCHING_TABLE) || !WoodenArrowMenu.enabled(level)) return;
        if (event.getEntity() instanceof ServerPlayer player)
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) ->
                new WoodenArrowMenu(id, inventory, ContainerLevelAccess.create(level, pos)), Blocks.FLETCHING_TABLE.getName()));
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void syncDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        syncOptions(event);
    }

    @SubscribeEvent
    public static void syncLogin(PlayerEvent.PlayerLoggedInEvent event) {
        syncOptions(event);
    }

    private static void syncOptions(PlayerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player)
            com.github.edg_thexu.better_experience.networks.c2s.WorldOptionsPacket.handle(player, new com.github.edg_thexu.better_experience.networks.c2s.WorldOptionsPacket(0, false, 0, WorldOptions.Values.DEFAULT));
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player instanceof ServerPlayer) PotionBagEffects.tick(player);
    }

    @SubscribeEvent
    public static void PlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        event.getEntity().sendSystemMessage(Component.translatable("better_experience.welcome_message"));
    }

    @SubscribeEvent
    public static void entityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ForbiddenConfig.sync(player);
            ModUtils.sendToPlayer(player, new PotionApplyPacketC2S(player.getData(ModAttachments.AUTO_POTION)));
            ClientBoundConfigPacket.sync(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void playerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        syncOptions(event);
        if (event.getEntity() instanceof ServerPlayer player) {
            // 同步所有相关容器
            ForbiddenConfig.sync(player);
            ModUtils.sendToPlayer(player, new PotionApplyPacketC2S(player.getData(ModAttachments.AUTO_POTION)));
            if (CommonConfig.FILL_LIFE_ON_RESPAWN.get())
                player.setHealth(player.getMaxHealth());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void breakSpeed(PlayerEvent.BreakSpeed event) {
        event.setNewSpeed((float) (event.getNewSpeed() * CommonConfig.BLOCK_BREAK_SPEED_MULTIPLIER.get()));
    }

}

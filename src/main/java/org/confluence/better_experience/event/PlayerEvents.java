package org.confluence.better_experience.event;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.attachment.EnderChestAttachment;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.module.autopotion.ForbiddenConfig;
import org.confluence.better_experience.module.autopotion.PlayerInventoryManager;
import org.confluence.better_experience.module.potionbag.PotionBagEffects;
import org.confluence.better_experience.module.worldoptions.PortableBuffStations;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.better_experience.networks.c2s.PotionApplyPacketC2S;
import org.confluence.better_experience.networks.s2c.ClientBoundConfigPacket;


@EventBusSubscriber(modid = Better_experience.MODID)
public class PlayerEvents {
    @SubscribeEvent
    public static void playerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        PlayerInventoryManager.getInstance().detect(player);
        PotionBagEffects.tick(player);
        if (player instanceof ServerPlayer serverPlayer
            && WorldOptions.enabled(player.level(), WorldOptions.Feature.PORTABLE_BUFF_STATIONS)) {
            PortableBuffStations.tick(serverPlayer);
        }

    }

    @SubscribeEvent
    public static void entityJoinLevel(EntityJoinLevelEvent event) {
        // 欢迎语
        if (event.getEntity() instanceof ServerPlayer player) {
            if (player.connection.tickCount == 0)
                player.sendSystemMessage(Component.translatable("better_experience.welcome_message"));
            EnderChestAttachment.syncAll(player);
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
            // 同步所有相关容器
            EnderChestAttachment.syncAll(player);
            if (CommonConfig.FILL_LIFE_ON_RESPAWN.get())
                player.setHealth(player.getMaxHealth());
        }
    }

}

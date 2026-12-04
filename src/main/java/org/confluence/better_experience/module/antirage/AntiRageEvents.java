package org.confluence.better_experience.module.antirage;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityInvulnerabilityCheckEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.module.spawning.SpawnController;
import org.confluence.better_experience.networks.s2c.AntiRageSnapshotPacket;

@EventBusSubscriber(modid = Better_experience.MODID)
public final class AntiRageEvents {
    private AntiRageEvents() {
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CommonConfig.ANTI_RAGE_MODE.get()) {
            player.getData(ModAttachments.ANTI_RAGE).recordDeath(now(player));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)
            || !CommonConfig.ANTI_RAGE_MODE.get() || !player.hasData(ModAttachments.ANTI_RAGE)) return;
        var state = player.getData(ModAttachments.ANTI_RAGE);
        int seconds = state.respawn(now(player));
        if (seconds > 0)
            player.displayClientMessage(Component.translatable("better_experience.anti_rage.protection", seconds), true);
        if (state.hasPrompt()) {
            if (SpawnController.canEdit(player)
                && !player.server.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                PacketDistributor.sendToPlayer(player, new AntiRageSnapshotPacket(true, true, true));
            } else {
                state.clearPrompt();
            }
        }
    }

    public static void answerPrompt(ServerPlayer player, boolean enable) {
        if (!player.hasData(ModAttachments.ANTI_RAGE)) return;
        var state = player.getData(ModAttachments.ANTI_RAGE);
        if (!state.hasPrompt()) return;
        state.clearPrompt();
        if (enable && CommonConfig.ANTI_RAGE_MODE.get() && SpawnController.canEdit(player)) {
            player.server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, player.server);
        }
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.hasData(ModAttachments.ANTI_RAGE)) return;
        if (CommonConfig.ANTI_RAGE_MODE.get()) player.getData(ModAttachments.ANTI_RAGE).decay(now(player));
        else player.removeData(ModAttachments.ANTI_RAGE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInvulnerabilityCheck(EntityInvulnerabilityCheckEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && CommonConfig.ANTI_RAGE_MODE.get()
            && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && player.hasData(ModAttachments.ANTI_RAGE)
            && player.getData(ModAttachments.ANTI_RAGE).protectedAt(now(player))) {
            event.setInvulnerable(true);
        }
    }
}

package com.github.edg_thexu.better_experience.module.antirage;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.module.spawning.SpawnController;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.s2c.AntiRageSnapshotPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(modid = Better_experience.MODID)
public final class AntiRageEvents {
    private AntiRageEvents() {
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && WorldOptions.enabled(player.level(), WorldOptions.Feature.ANTI_RAGE)) {
            player.getData(ModAttachments.ANTI_RAGE).recordDeath(now(player));
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered() || !(event.getEntity() instanceof ServerPlayer player)
            || !WorldOptions.enabled(player.level(), WorldOptions.Feature.ANTI_RAGE) || !player.hasData(ModAttachments.ANTI_RAGE))
            return;
        var state = player.getData(ModAttachments.ANTI_RAGE);
        int seconds = state.respawn(now(player));
        if (seconds > 0)
            player.displayClientMessage(Component.translatable("better_experience.anti_rage.protection", seconds), true);
        if (state.hasPrompt()) {
            if (SpawnController.canEdit(player)
                && !player.server.getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new AntiRageSnapshotPacket(true, true, true));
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
        if (enable && WorldOptions.enabled(player.level(), WorldOptions.Feature.ANTI_RAGE) && SpawnController.canEdit(player)) {
            player.server.getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, player.server);
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || !player.hasData(ModAttachments.ANTI_RAGE))
            return;
        if (WorldOptions.enabled(player.level(), WorldOptions.Feature.ANTI_RAGE))
            player.getData(ModAttachments.ANTI_RAGE).decay(now(player));
        else player.removeData(ModAttachments.ANTI_RAGE);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInvulnerabilityCheck(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && WorldOptions.enabled(player.level(), WorldOptions.Feature.ANTI_RAGE)
            && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
            && player.hasData(ModAttachments.ANTI_RAGE)
            && player.getData(ModAttachments.ANTI_RAGE).protectedAt(now(player))) {
            event.setCanceled(true);
        }
    }
}

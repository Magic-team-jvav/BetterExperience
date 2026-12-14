package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.spawning.SpawnController;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.networks.s2c.AntiRageSnapshotPacket;
import com.github.edg_thexu.better_experience.utils.ModUtils;
import io.netty.buffer.ByteBuf;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record AntiRageSettingsPacket(boolean update, boolean enabled) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("anti_rage_settings");
    public static final PortStreamCodec<ByteBuf, AntiRageSettingsPacket> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.BOOL, AntiRageSettingsPacket::update, PortByteBufCodecs.BOOL, AntiRageSettingsPacket::enabled, AntiRageSettingsPacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        var options = WorldOptions.get(player.server);
        boolean editable = SpawnController.canEdit(player);
        if (update && editable) {
            WorldOptionsPacket.handle(player, new WorldOptionsPacket(0, true, 0, options.snapshot(player.server).with(WorldOptions.Feature.ANTI_RAGE, enabled)));
        }
        ModUtils.sendToPlayer(player, new AntiRageSnapshotPacket(options.values().enabled(WorldOptions.Feature.ANTI_RAGE), editable, false));
    }
}

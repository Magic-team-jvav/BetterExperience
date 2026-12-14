package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.autopotion.ForbiddenConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortPacketDistributor;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record SyncDataS2C(ForbiddenConfig config) implements IPortPacket.S2C {
    public static final ResourceLocation ID = Better_experience.space("sync_data");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, SyncDataS2C> STREAM_CODEC = PortByteBufCodecs.fromCodecWithRegistries(ForbiddenConfig.CODEC.codec()).map(SyncDataS2C::new, SyncDataS2C::config);

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(Player player) {
        ForbiddenConfig.handleServer(config);
    }

    public static void syncForbiddenConfig(ServerPlayer player) {
        PortPacketDistributor.sendToPlayer(player, new SyncDataS2C(ForbiddenConfig.getInstance()));
    }

    public static void syncForbiddenConfig() {
        PortPacketDistributor.sendToAllPlayers(new SyncDataS2C(ForbiddenConfig.getInstance()));
    }
}

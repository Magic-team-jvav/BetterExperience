package com.github.edg_thexu.better_experience.networks;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.networks.c2s.PotionApplyPacketC2S;
import com.github.edg_thexu.better_experience.networks.c2s.ServerBoundPacketC2S;
import com.github.edg_thexu.better_experience.networks.c2s.SpawnControlPacket;
import com.github.edg_thexu.better_experience.networks.c2s.WorldOptionsPacket;
import com.github.edg_thexu.better_experience.networks.s2c.ClientBoundConfigPacket;
import com.github.edg_thexu.better_experience.networks.s2c.SpawnSnapshotPacket;
import com.github.edg_thexu.better_experience.networks.s2c.WorldOptionsSnapshotPacket;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class NetworkHandler {
    public static final String PROTOCOL_VERSION = "3";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(Better_experience.space("forge_packets"), () -> PROTOCOL_VERSION, PROTOCOL_VERSION::equals, PROTOCOL_VERSION::equals);

    public static void register() {
        int packetId = 0;
        com.github.edg_thexu.better_experience.networks.s2c.AntiRageSnapshotPacket.register(packetId++);
        CHANNEL.registerMessage(packetId++, SpawnSnapshotPacket.class, (packet, buf) -> SpawnSnapshotPacket.STREAM_CODEC.encode(buf, packet),
            SpawnSnapshotPacket.STREAM_CODEC::decode, SpawnSnapshotPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(packetId++, SpawnControlPacket.class, (packet, buf) -> SpawnControlPacket.STREAM_CODEC.encode(buf, packet),
            SpawnControlPacket.STREAM_CODEC::decode, SpawnControlPacket::handle, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(packetId++, WorldOptionsSnapshotPacket.class, (packet, buf) -> WorldOptionsSnapshotPacket.STREAM_CODEC.encode(buf, packet),
            WorldOptionsSnapshotPacket.STREAM_CODEC::decode, WorldOptionsSnapshotPacket::handle, java.util.Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(packetId++, WorldOptionsPacket.class, (packet, buf) -> WorldOptionsPacket.STREAM_CODEC.encode(buf, packet),
            WorldOptionsPacket.STREAM_CODEC::decode, WorldOptionsPacket::handle, java.util.Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(packetId++,  PotionApplyPacketC2S.class,  PotionApplyPacketC2S::encode,  PotionApplyPacketC2S::decode,  PotionApplyPacketC2S::handle);
        CHANNEL.registerMessage(packetId++,  ServerBoundPacketC2S.class,  ServerBoundPacketC2S::encode,  ServerBoundPacketC2S::decode,  ServerBoundPacketC2S::handle);
        CHANNEL.registerMessage(packetId++,  ClientBoundConfigPacket.class,  ClientBoundConfigPacket::encode,  ClientBoundConfigPacket::decode,  ClientBoundConfigPacket::handle);
    }
}

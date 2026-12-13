package org.confluence.better_experience.networks.s2c;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.Minecraft;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModAttachments;
import org.jetbrains.annotations.NotNull;

public record ClientBoundConfigPacket(boolean nearbyTransfer) implements CustomPacketPayload {

    public static final StreamCodec<ByteBuf, ClientBoundConfigPacket> STREAM_CODEC = ByteBufCodecs.BOOL.map(
        ClientBoundConfigPacket::new, ClientBoundConfigPacket::nearbyTransfer
    ).cast();

    public static final Type<ClientBoundConfigPacket> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Better_experience.MODID, "client_bound_config_packet_s2c"));

    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;

    }

    public static void handle(ClientBoundConfigPacket packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) player.getData(ModAttachments.TEMP_DATA).setNearbyRecipeTransfer(packet.nearbyTransfer);
        });
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ClientBoundConfigPacket(CommonConfig.QUICK_JEI_FETCH.get()));
    }

    public static void syncAll() {
        PacketDistributor.sendToAllPlayers(new ClientBoundConfigPacket(CommonConfig.QUICK_JEI_FETCH.get()));
    }
}

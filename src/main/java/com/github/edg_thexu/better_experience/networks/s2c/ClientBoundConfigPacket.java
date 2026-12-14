package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.utils.ModUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ClientBoundConfigPacket(boolean autoPotion, boolean nearbyTransfer) {
    public static ClientBoundConfigPacket decode(FriendlyByteBuf buf) {
        return new ClientBoundConfigPacket(buf.readBoolean(), buf.readBoolean());
    }

    public static void encode(ClientBoundConfigPacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.autoPotion);
        buf.writeBoolean(packet.nearbyTransfer);
    }

    public static void handle(ClientBoundConfigPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var player = Minecraft.getInstance().player;
            if (player != null) player.getData(ModAttachments.TEMP_DATA).setNearbyRecipeTransfer(packet.nearbyTransfer);
        });
    }

    private static ClientBoundConfigPacket snapshot() {
        return new ClientBoundConfigPacket(CommonConfig.AUTO_POTION_OPEN.get(), CommonConfig.QUICK_JEI_FETCH.get());
    }

    public static void sync(ServerPlayer player) {
        ModUtils.sendToPlayer(player, snapshot());
    }

    public static void syncAll() {
        ModUtils.sendToAllPlayers(snapshot());
    }
}
